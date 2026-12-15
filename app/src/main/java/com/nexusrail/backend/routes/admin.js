const router = require('express').Router();
const auth = require('../middleware/auth');
const role = require('../middleware/roleCheck');
const { pool } = require('../config/mysql');
const LostItem = require('../models/mongo/LostItem');
const User = require('../models/mongo/User');
const mongoose = require('mongoose');
const bcrypt = require('bcryptjs');

// 1. DASHBOARD STATS
router.get('/stats', auth, role('admin'), async (req, res) => {
    try {
        const dbPool = require('../config/mysql').getPool ? require('../config/mysql').getPool() : pool;
        let trainRows = [{ count: 0 }];
        let bookingRows = [{ count: 0 }];
        let todayBookings = [{ count: 0, revenue: 0 }];

        try {
            const [t] = await dbPool.query('SELECT COUNT(*) as count FROM trains');
            if (t) trainRows = t;
        } catch (e) {}

        try {
            const [b] = await dbPool.query('SELECT COUNT(*) as count FROM bookings');
            if (b) bookingRows = b;
        } catch (e) {}

        const today = new Date();
        today.setHours(0, 0, 0, 0);
        try {
            const [tb] = await dbPool.query(
                'SELECT COUNT(*) as count, COALESCE(SUM(fare),0) as revenue FROM bookings WHERE booked_at >= ?',
                [today]
            );
            if (tb) todayBookings = tb;
        } catch (e) {}

        let userCount = 0, staffCount = 0, lostCount = 0, foundCount = 0, solvedCount = 0, openCount = 0;
        if (mongoose.connection.readyState === 1) {
            try {
                userCount = await User.countDocuments({ role: 'user' }).maxTimeMS(2000);
                staffCount = await User.countDocuments({ role: 'staff' }).maxTimeMS(2000);
                lostCount = await LostItem.countDocuments({ type: 'LOST' }).maxTimeMS(2000);
                foundCount = await LostItem.countDocuments({ type: 'FOUND' }).maxTimeMS(2000);
                solvedCount = await LostItem.countDocuments({ status: { $in: ['CLOSED', 'RETURNED'] } }).maxTimeMS(2000);
                openCount = await LostItem.countDocuments({ status: 'OPEN' }).maxTimeMS(2000);
            } catch (e) {}
        }

        res.json({
            success: true,
            data: {
                active_trains: trainRows[0].count,
                total_bookings: bookingRows[0].count,
                today_bookings: todayBookings[0].count,
                today_revenue: todayBookings[0].revenue,
                total_users: userCount,
                total_staff: staffCount,
                lost_reports: lostCount,
                found_reports: foundCount,
                solved_cases: solvedCount,
                open_cases: openCount
            }
        });
    } catch (e) {
        console.error("Admin Stats Error:", e);
        res.status(500).json({ success: false, message: e.message });
    }
});

// 2. MANAGE TRAINS
router.get('/trains/all', auth, role('admin'), async (req, res) => {
    try {
        const dbPool = require('../config/mysql').getPool ? require('../config/mysql').getPool() : pool;
        const [trains] = await dbPool.query('SELECT * FROM trains ORDER BY created_at DESC').catch(() => [[]]);
        const formatted = (trains || []).map(t => ({
            id: t.id ? t.id.toString() : '0',
            trainNumber: t.id || '',
            name: t.name || '',
            fromStation: t.from_station || '',
            toStation: t.to_station || '',
            departure: t.departure || '',
            arrival: t.arrival || '',
            baseFare: t.base_fare || 0
        }));
        res.json({ success: true, data: formatted });
    } catch (e) {
        res.status(500).json({ success: false, message: e.message });
    }
});

router.post('/trains/add', auth, role('admin'), async (req, res) => {
    try {
        const dbPool = require('../config/mysql').getPool ? require('../config/mysql').getPool() : pool;
        const { name, number, from, to, departure, arrival, baseFare } = req.body;
        if (!name || !number || !from || !to || !departure || !arrival) {
            return res.status(400).json({ success: false, message: 'All fields are required' });
        }
        await dbPool.query(
            'INSERT INTO trains (id, name, from_station, to_station, departure, arrival) VALUES (?, ?, ?, ?, ?, ?)',
            [number, name, from, to, departure, arrival]
        );
        res.json({ success: true, data: { id: number, trainNumber: number, name, fromStation: from, toStation: to, departure, arrival, baseFare: baseFare || 0 } });
    } catch (e) {
        res.status(500).json({ success: false, message: e.message });
    }
});

router.put('/trains/:id', auth, role('admin'), async (req, res) => {
    try {
        const dbPool = require('../config/mysql').getPool ? require('../config/mysql').getPool() : pool;
        const { name, number, from, to, departure, arrival, baseFare } = req.body;
        await dbPool.query(
            'UPDATE trains SET name=?, from_station=?, to_station=?, departure=?, arrival=? WHERE id=?',
            [name, from, to, departure, arrival, req.params.id]
        );
        res.json({ success: true, message: 'Train updated' });
    } catch (e) {
        res.status(500).json({ success: false, message: e.message });
    }
});

router.delete('/trains/:id', auth, role('admin'), async (req, res) => {
    try {
        const dbPool = require('../config/mysql').getPool ? require('../config/mysql').getPool() : pool;
        await dbPool.query('DELETE FROM trains WHERE id = ?', [req.params.id]);
        res.json({ success: true, message: 'Train deleted' });
    } catch (e) {
        res.status(500).json({ success: false, message: e.message });
    }
});

// 3. MANAGE STAFF & USERS
router.post('/staff/add', auth, role('admin'), async (req, res) => {
    try {
        const { name, email, phone, password } = req.body;
        if (!name || !email || !password) {
            return res.status(400).json({ success: false, message: 'Name, email and password are required' });
        }

        let existing = null;
        if (mongoose.connection.readyState === 1) {
            try {
                existing = await User.findOne({ email }).maxTimeMS(2000);
            } catch (e) {}
        }

        if (existing) {
            return res.status(400).json({ success: false, message: 'Email already registered' });
        }

        const hashedPassword = await bcrypt.hash(password, 10);
        const uid = 'staff_' + Math.random().toString(36).substr(2, 9);

        let newUser = { uid, name, email, phone, role: 'staff', staffStation: '' };
        if (mongoose.connection.readyState === 1) {
            try {
                const userDoc = new User({ uid, name, email, phone, password: hashedPassword, role: 'staff' });
                await userDoc.save();
                newUser = userDoc.toObject();
                delete newUser.password;
            } catch (e) {}
        }

        res.json({ success: true, data: newUser });
    } catch (e) {
        console.error('Add Staff Error:', e);
        res.status(500).json({ success: false, message: e.message });
    }
});

router.get('/staff', auth, role('admin'), async (req, res) => {
    try {
        let staff = [];
        if (mongoose.connection.readyState === 1) {
            try {
                staff = await User.find({ role: 'staff' }, '-password').lean().maxTimeMS(2000);
            } catch (e) {}
        }
        res.json({ success: true, data: staff });
    } catch (e) {
        res.status(500).json({ success: false, message: e.message });
    }
});

router.delete('/staff/:id', auth, role('admin'), async (req, res) => {
    try {
        if (mongoose.connection.readyState === 1) {
            try {
                await User.findByIdAndDelete(req.params.id);
            } catch (e) {}
        }
        res.json({ success: true, message: 'Staff removed' });
    } catch (e) {
        res.status(500).json({ success: false, message: e.message });
    }
});

router.get('/users', auth, role('admin'), async (req, res) => {
    try {
        let users = [];
        if (mongoose.connection.readyState === 1) {
            try {
                users = await User.find({ role: 'user' }, '-password').lean().maxTimeMS(2000);
            } catch (e) {}
        }
        res.json({ success: true, data: users });
    } catch (e) {
        res.status(500).json({ success: false, message: e.message });
    }
});

router.delete('/users/:id', auth, role('admin'), async (req, res) => {
    try {
        if (mongoose.connection.readyState === 1) {
            try {
                await User.findByIdAndDelete(req.params.id);
            } catch (e) {}
        }
        res.json({ success: true, message: 'User removed' });
    } catch (e) {
        res.status(500).json({ success: false, message: e.message });
    }
});

// 4. ASSIGN TRAINS TO STAFF
router.post('/staff/assign-train', auth, role('admin'), async (req, res) => {
    try {
        const { staffUid, trainNumber } = req.body;
        if (!staffUid || !trainNumber) {
            return res.status(400).json({ success: false, message: 'Staff UID and Train Number are required' });
        }

        let staff = { uid: staffUid, name: 'Staff Member', staffStation: trainNumber };
        if (mongoose.connection.readyState === 1) {
            try {
                const updated = await User.findOneAndUpdate(
                    { uid: staffUid, role: 'staff' },
                    { staffStation: trainNumber },
                    { new: true }
                ).maxTimeMS(2000);
                if (updated) staff = updated;
            } catch (e) {}
        }

        res.json({ success: true, message: `Train ${trainNumber} assigned`, data: staff });
    } catch (e) {
        res.status(500).json({ success: false, message: e.message });
    }
});

// 5. GLOBAL BOOKINGS
router.get('/bookings', auth, role('admin'), async (req, res) => {
    try {
        const dbPool = require('../config/mysql').getPool ? require('../config/mysql').getPool() : pool;
        const [bookings] = await dbPool.query(`
            SELECT
                b.id,
                b.user_id as userId,
                b.train_id as trainId,
                b.journey_date as journeyDate,
                b.pnr_number as pnrNumber,
                b.seat_id as seatId,
                b.fare,
                b.passenger_name as passengerName,
                b.passenger_gender as passengerGender,
                b.payment_status as paymentStatus,
                b.booking_status as bookingStatus,
                b.booked_at as bookedAt,
                t.name as trainName
            FROM bookings b
            LEFT JOIN trains t ON b.train_id = t.id
            ORDER BY b.booked_at DESC
        `).catch(() => [[]]);
        res.json({ success: true, data: bookings || [] });
    } catch (e) {
        res.status(500).json({ success: false, message: e.message });
    }
});

// 5. LOST & FOUND - Full admin control
router.get('/lost-found', auth, role('admin', 'staff'), async (req, res) => {
    try {
        const { status, type, page = 1, limit = 100 } = req.query;
        let items = [];
        if (mongoose.connection.readyState === 1) {
            try {
                const filter = {};
                if (status && status !== 'ALL') filter.status = status;
                if (type && type !== 'ALL')   filter.type   = type;

                items = await LostItem.find(filter)
                    .sort({ createdAt: -1 })
                    .skip((parseInt(page) - 1) * parseInt(limit))
                    .limit(parseInt(limit))
                    .maxTimeMS(2000);
            } catch (e) {}
        }
        res.json({ success: true, data: items });
    } catch (e) {
        res.status(500).json({ success: false, message: e.message });
    }
});

router.put('/lost-found/:id', auth, role('admin'), async (req, res) => {
    try {
        const { status, adminNote, assignedStaffId } = req.body;
        let item = { _id: req.params.id, status: status || 'OPEN' };
        if (mongoose.connection.readyState === 1) {
            try {
                const update = { updatedAt: new Date() };
                if (status) update.status = status;
                if (assignedStaffId) update.assignedStaffId = assignedStaffId;
                if (adminNote) {
                    update.$push = {
                        staffNotes: {
                            staffId: req.user.id || req.user._id || 'admin',
                            note: adminNote,
                            timestamp: new Date()
                        }
                    };
                }
                const updated = await LostItem.findByIdAndUpdate(req.params.id, update, { new: true }).maxTimeMS(2000);
                if (updated) item = updated;
            } catch (e) {}
        }
        res.json({ success: true, data: item });
    } catch (e) {
        res.status(500).json({ success: false, message: e.message });
    }
});

router.delete('/lost-found/:id', auth, role('admin'), async (req, res) => {
    try {
        if (mongoose.connection.readyState === 1) {
            try {
                await LostItem.findByIdAndDelete(req.params.id);
            } catch (e) {}
        }
        res.json({ success: true, message: 'Report deleted' });
    } catch (e) {
        res.status(500).json({ success: false, message: e.message });
    }
});

// 6. ANALYTICS
router.get('/analytics', auth, role('admin'), async (req, res) => {
    try {
        const dbPool = require('../config/mysql').getPool ? require('../config/mysql').getPool() : pool;

        const [dailyBookings] = await dbPool.query(`
            SELECT DATE(booked_at) as date, COUNT(*) as count, COALESCE(SUM(fare),0) as revenue
            FROM bookings WHERE booked_at >= DATE_SUB(NOW(), INTERVAL 7 DAY)
            GROUP BY DATE(booked_at) ORDER BY date ASC
        `).catch(() => [[]]);

        const [topTrains] = await dbPool.query(`
            SELECT t.name, t.id as train_number, COUNT(b.id) as bookings
            FROM trains t LEFT JOIN bookings b ON b.train_id = t.id
            GROUP BY t.id ORDER BY bookings DESC LIMIT 5
        `).catch(() => [[]]);

        let lfStats = [];
        if (mongoose.connection.readyState === 1) {
            try {
                lfStats = await LostItem.aggregate([
                    { $group: { _id: '$status', count: { $sum: 1 } } }
                ]).maxTimeMS(2000);
            } catch (e) {}
        }

        res.json({ success: true, data: { dailyBookings: dailyBookings || [], topTrains: topTrains || [], lfStats: lfStats || [] } });
    } catch (e) {
        res.status(500).json({ success: false, message: e.message });
    }
});

module.exports = router;
