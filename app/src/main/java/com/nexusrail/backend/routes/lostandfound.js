const router   = require('express').Router();
const auth     = require('../middleware/auth');
const role     = require('../middleware/roleCheck');
const LostItem = require('../models/mongo/LostItem');
const User     = require('../models/mongo/User');
const { findMatches } = require('../services/matchEngine');
const { sendPushToUser } = require('../services/notifier');

// USER: report a lost item
router.post('/report-lost', auth, async (req, res) => {
    try {
        const { itemName, category, description, trainNumber,
                coachNumber, seatNumber, stationName,
                dateOfIncident, photoUrls } = req.body;

        const item = await LostItem.create({
            type: 'LOST',
            reporterId: req.user.uid,
            reporterName: req.user.name,
            reporterEmail: req.user.email,
            reporterPhone: req.user.phone,
            itemName, category, description, trainNumber,
            coachNumber, seatNumber, stationName,
            dateOfIncident: (dateOfIncident && !isNaN(Date.parse(dateOfIncident))) ? new Date(dateOfIncident) : new Date(),
            photoUrls
        });

        // Run matching engine asynchronously
        try {
            findMatches(item).then(async matches => {
                if (matches && matches.length > 0) {
                    // Update status
                    await LostItem.findByIdAndUpdate(item._id, {
                        status: 'MATCHED',
                        matchedItemId: matches[0]._id,
                        matchScore: matches[0].score
                    });
                    // Notify user
                    await sendPushToUser(req.user.uid,
                        'Possible Match Found!',
                        `We may have found your ${itemName}. Check the Lost & Found section.`
                    );
                }
            }).catch(err => console.error("Match Engine Error:", err));
        } catch (matchErr) {
            console.error("Match Engine Start Error:", matchErr);
        }

        res.status(201).json({ success: true, data: item });
    } catch (e) {
        console.error("Report Lost Error:", e);
        res.status(500).json({ success: false, message: e.message });
    }
});

// USER: report a found item
router.post('/report-found', auth, async (req, res) => {
    try {
        const itemData = {
            type: 'FOUND',
            reporterId: req.user.uid,
            reporterName: req.user.name,
            reporterEmail: req.user.email,
            reporterPhone: req.user.phone,
            ...req.body,
            dateOfIncident: (req.body.dateOfIncident && !isNaN(Date.parse(req.body.dateOfIncident))) ? new Date(req.body.dateOfIncident) : new Date()
        };

        const item = await LostItem.create(itemData);

        try {
            findMatches(item).then(async matches => {
                if (matches && matches.length > 0) {
                    await LostItem.findByIdAndUpdate(item._id, {
                        status: 'MATCHED',
                        matchedItemId: matches[0]._id
                    });
                    await sendPushToUser(matches[0].reporterId,
                        'Your item may have been found!',
                        `Someone reported finding your ${item.itemName}. Check the app!`
                    );
                }
            }).catch(err => console.error("Match Engine Error:", err));
        } catch (matchErr) {
            console.error("Match Engine Start Error:", matchErr);
        }

        res.status(201).json({ success: true, data: item });
    } catch (e) {
        console.error("Report Found Error:", e);
        res.status(500).json({ success: false, message: e.message });
    }
});

// STAFF: get all open complaints assigned to staff
router.get('/staff/assigned', auth, role('staff', 'admin'), async (req, res) => {
    try {
        const items = await LostItem.find({
            $or: [
                { assignedStaffId: req.user.uid },
                { assignedStaffId: null, status: 'OPEN' }
            ]
        }).sort({ createdAt: -1 });
        res.json({ success: true, data: items });
    } catch (e) {
        res.status(500).json({ success: false, message: e.message });
    }
});

// STAFF: update complaint status + add note
router.put('/staff/update/:id', auth, role('staff', 'admin'), async (req, res) => {
    try {
        const { status, note, contactMethod, contactResult } = req.body;
        const update = { status, assignedStaffId: req.user.uid, assignedAt: new Date() };

        const item = await LostItem.findByIdAndUpdate(req.params.id, {
            $set: update,
            $push: {
                staffNotes: { staffId: req.user.uid, note },
                contactHistory: {
                    method: contactMethod,
                    result: contactResult
                }
            }
        }, { new: true });

        // Notify reporter of status change
        if (status === 'RETURNED') {
            await sendPushToUser(item.reporterId,
                'Great news!',
                `Your item "${item.itemName}" has been marked as returned.`
            );
        }

        res.json({ success: true, data: item });
    } catch (e) {
        res.status(500).json({ success: false, message: e.message });
    }
});

// ADMIN/STAFF: get all complaints with filters
router.get('/all-reports', auth, role('admin', 'staff'), async (req, res) => {
    try {
        const { status, type, page = 1, limit = 100 } = req.query;
        const filter = {};
        if (status && status !== 'ALL') filter.status = status;
        if (type && type !== 'ALL')   filter.type   = type;

        const items = await LostItem.find(filter)
            .sort({ createdAt: -1 })
            .skip((parseInt(page) - 1) * parseInt(limit))
            .limit(parseInt(limit));

        const total = await LostItem.countDocuments(filter);

        res.json({ success: true, data: items,
                   pagination: { page: Number(page), limit: Number(limit), total } });
    } catch (e) {
        res.status(500).json({ success: false, message: e.message });
    }
});

// GET: get all reports (Public/User) - Filtered to show relevant status but accessible to all
router.get('/all', auth, async (req, res) => {
    try {
        const items = await LostItem.find()
            .select('itemName category status trainNumber stationName dateOfIncident type createdAt reporterName photoUrls')
            .sort({ createdAt: -1 });
        res.json({ success: true, data: items });
    } catch (e) {
        res.status(500).json({ success: false, message: e.message });
    }
});

// GET: get my reports
router.get('/my-reports', auth, async (req, res) => {
    try {
        const items = await LostItem.find({ reporterId: req.user.uid })
            .sort({ createdAt: -1 });
        res.json({ success: true, data: items });
    } catch (e) {
        res.status(500).json({ success: false, message: e.message });
    }
});

module.exports = router;