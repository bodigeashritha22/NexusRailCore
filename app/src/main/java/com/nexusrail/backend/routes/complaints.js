const router = require('express').Router();
const auth = require('../middleware/auth');
const role = require('../middleware/roleCheck');
const Complaint = require('../models/mongo/Complaint');
const { sendPushToUser } = require('../services/notifier');

// USER: Report a complaint
router.post('/report', auth, async (req, res) => {
    try {
        const { trainNumber, coachNumber, seatNumber, issueType, description, severity } = req.body;

        const complaint = new Complaint({
            reporterId: req.user.uid,
            reporterName: req.user.name,
            reporterPhone: req.user.phone,
            trainNumber,
            coachNumber,
            seatNumber,
            issueType,
            description,
            severity: severity || 'MEDIUM'
        });

        await complaint.save();
        res.status(201).json({ success: true, data: complaint });
    } catch (e) {
        res.status(500).json({ success: false, message: e.message });
    }
});

// USER: Get my complaints
router.get('/my', auth, async (req, res) => {
    try {
        const complaints = await Complaint.find({ reporterId: req.user.uid }).sort({ createdAt: -1 });
        res.json({ success: true, data: complaints });
    } catch (e) {
        res.status(500).json({ success: false, message: e.message });
    }
});

// STAFF: Get complaints for assigned train
router.get('/staff/assigned/:trainNumber', auth, role('staff', 'admin'), async (req, res) => {
    try {
        const complaints = await Complaint.find({
            trainNumber: req.params.trainNumber,
            status: { $ne: 'CLOSED' }
        }).sort({ createdAt: -1 });
        res.json({ success: true, data: complaints });
    } catch (e) {
        res.status(500).json({ success: false, message: e.message });
    }
});

// STAFF: Update complaint status/resolution
router.put('/resolve/:id', auth, role('staff', 'admin'), async (req, res) => {
    try {
        const { status, resolutionNote } = req.body;
        const update = {
            status,
            resolutionNote,
            assignedStaffId: req.user.uid,
            resolvedAt: status === 'RESOLVED' || status === 'CLOSED' ? new Date() : undefined
        };

        const complaint = await Complaint.findByIdAndUpdate(req.params.id, update, { new: true });

        // Notify user
        await sendPushToUser(complaint.reporterId,
            'Complaint Updated',
            `Your complaint regarding ${complaint.issueType} is now ${status}.`
        );

        res.json({ success: true, data: complaint });
    } catch (e) {
        res.status(500).json({ success: false, message: e.message });
    }
});

module.exports = router;