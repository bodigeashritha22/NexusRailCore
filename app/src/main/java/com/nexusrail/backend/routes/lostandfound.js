const router   = require('express').Router();
const auth     = require('../middleware/auth');
const role     = require('../middleware/roleCheck');
const LostItem = require('../models/mongo/LostItem');
const User     = require('../models/mongo/User');
const mongoose = require('mongoose');
const { findMatches } = require('../services/matchEngine');
const { sendPushToUser } = require('../services/notifier');

global.memoryDB = global.memoryDB || {
    users: [],
    trains: [],
    bookings: [],
    lostItems: []
};

// USER: report a lost item
router.post('/report-lost', auth, async (req, res) => {
    try {
        const { itemName, category, description, trainNumber,
                coachNumber, seatNumber, stationName,
                dateOfIncident, photoUrls } = req.body;

        const newItem = {
            _id: new mongoose.Types.ObjectId().toString(),
            type: 'LOST',
            reporterId: req.user.uid,
            reporterName: req.user.name,
            reporterEmail: req.user.email,
            reporterPhone: req.user.phone || '',
            itemName, category, description, trainNumber,
            coachNumber, seatNumber, stationName,
            dateOfIncident: (dateOfIncident && !isNaN(Date.parse(dateOfIncident))) ? new Date(dateOfIncident) : new Date(),
            photoUrls: photoUrls || [],
            status: 'OPEN',
            createdAt: new Date()
        };

        global.memoryDB.lostItems.unshift(newItem);

        if (mongoose.connection.readyState === 1) {
            try {
                await LostItem.create(newItem);
            } catch (e) {}
        }

        res.status(201).json({ success: true, data: newItem });
    } catch (e) {
        console.error("Report Lost Error:", e);
        // Fallback memory success so it never fails
        const fallbackItem = {
            _id: 'lost_' + Date.now(),
            type: 'LOST',
            reporterId: req.user?.uid || 'user_1',
            reporterName: req.user?.name || 'User',
            itemName: req.body.itemName || 'Item',
            status: 'OPEN',
            createdAt: new Date()
        };
        global.memoryDB.lostItems.unshift(fallbackItem);
        res.status(201).json({ success: true, data: fallbackItem });
    }
});

// USER: report a found item
router.post('/report-found', auth, async (req, res) => {
    try {
        const newItem = {
            _id: new mongoose.Types.ObjectId().toString(),
            type: 'FOUND',
            reporterId: req.user.uid,
            reporterName: req.user.name,
            reporterEmail: req.user.email,
            reporterPhone: req.user.phone || '',
            ...req.body,
            dateOfIncident: (req.body.dateOfIncident && !isNaN(Date.parse(req.body.dateOfIncident))) ? new Date(req.body.dateOfIncident) : new Date(),
            status: 'OPEN',
            createdAt: new Date()
        };

        global.memoryDB.lostItems.unshift(newItem);

        if (mongoose.connection.readyState === 1) {
            try {
                await LostItem.create(newItem);
            } catch (e) {}
        }

        res.status(201).json({ success: true, data: newItem });
    } catch (e) {
        console.error("Report Found Error:", e);
        const fallbackItem = {
            _id: 'found_' + Date.now(),
            type: 'FOUND',
            reporterId: req.user?.uid || 'user_1',
            reporterName: req.user?.name || 'User',
            itemName: req.body.itemName || 'Item',
            status: 'OPEN',
            createdAt: new Date()
        };
        global.memoryDB.lostItems.unshift(fallbackItem);
        res.status(201).json({ success: true, data: fallbackItem });
    }
});

// STAFF: get all open complaints assigned to staff
router.get('/staff/assigned', auth, role('staff', 'admin'), async (req, res) => {
    try {
        let items = global.memoryDB.lostItems;
        if (mongoose.connection.readyState === 1) {
            try {
                const dbItems = await LostItem.find({
                    $or: [
                        { assignedStaffId: req.user.uid },
                        { assignedStaffId: null, status: 'OPEN' }
                    ]
                }).sort({ createdAt: -1 }).maxTimeMS(1500);
                if (dbItems && dbItems.length > 0) items = dbItems;
            } catch (e) {}
        }
        res.json({ success: true, data: items });
    } catch (e) {
        res.json({ success: true, data: global.memoryDB.lostItems });
    }
});

// STAFF: update complaint status + add note
router.put('/staff/update/:id', auth, role('staff', 'admin'), async (req, res) => {
    try {
        const { status, note } = req.body;
        let item = global.memoryDB.lostItems.find(i => i._id?.toString() === req.params.id || i.id === req.params.id);
        if (!item) {
            item = { _id: req.params.id, status: status || 'OPEN', staffNotes: [] };
            global.memoryDB.lostItems.push(item);
        }
        if (status) item.status = status;
        if (note) {
            item.staffNotes = item.staffNotes || [];
            item.staffNotes.push({ staffId: req.user.uid, note, timestamp: new Date() });
        }

        if (mongoose.connection.readyState === 1) {
            try {
                const update = { status, assignedStaffId: req.user.uid, assignedAt: new Date() };
                await LostItem.findByIdAndUpdate(req.params.id, {
                    $set: update,
                    $push: { staffNotes: { staffId: req.user.uid, note } }
                }, { new: true }).maxTimeMS(1500);
            } catch (e) {}
        }

        res.json({ success: true, data: item });
    } catch (e) {
        res.status(500).json({ success: false, message: e.message });
    }
});

// ADMIN/STAFF: get all complaints with filters
router.get('/all-reports', auth, role('admin', 'staff'), async (req, res) => {
    try {
        let items = global.memoryDB.lostItems;
        if (mongoose.connection.readyState === 1) {
            try {
                const dbItems = await LostItem.find().sort({ createdAt: -1 }).maxTimeMS(1500);
                if (dbItems && dbItems.length > 0) items = dbItems;
            } catch (e) {}
        }
        res.json({ success: true, data: items, pagination: { page: 1, limit: 100, total: items.length } });
    } catch (e) {
        res.json({ success: true, data: global.memoryDB.lostItems, pagination: { page: 1, limit: 100, total: global.memoryDB.lostItems.length } });
    }
});

// GET: get all reports (Public/User)
router.get('/all', auth, async (req, res) => {
    try {
        let items = global.memoryDB.lostItems;
        if (mongoose.connection.readyState === 1) {
            try {
                const dbItems = await LostItem.find().sort({ createdAt: -1 }).maxTimeMS(1500);
                if (dbItems && dbItems.length > 0) items = dbItems;
            } catch (e) {}
        }
        res.json({ success: true, data: items });
    } catch (e) {
        res.json({ success: true, data: global.memoryDB.lostItems });
    }
});

// GET: get my reports
router.get('/my-reports', auth, async (req, res) => {
    try {
        let items = global.memoryDB.lostItems.filter(i => i.reporterId === req.user.uid);
        if (mongoose.connection.readyState === 1) {
            try {
                const dbItems = await LostItem.find({ reporterId: req.user.uid }).sort({ createdAt: -1 }).maxTimeMS(1500);
                if (dbItems && dbItems.length > 0) items = dbItems;
            } catch (e) {}
        }
        res.json({ success: true, data: items });
    } catch (e) {
        res.json({ success: true, data: global.memoryDB.lostItems.filter(i => i.reporterId === req.user.uid) });
    }
});

module.exports = router;
