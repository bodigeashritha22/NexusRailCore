const router = require('express').Router();
const auth = require('../middleware/auth');
const role = require('../middleware/roleCheck');
const { pool } = require('../config/mysql');
const LostItem = require('../models/mongo/LostItem');
const User = require('../models/mongo/User');
const mongoose = require('mongoose');
const bcrypt = require('bcryptjs');
const { getDB, saveDB } = require('../config/memoryDB');

// 1. DASHBOARD STATS
router.get('/stats', auth, role('admin'), async (req, res) => {
    try {
        const db = getDB();
        const dbPool = require('../config/mysql').getPool ? require('../config/mysql').getPool() : pool;
        let trainRows = [{ count: db.trains.length }];
        let bookingRows = [{ count: db.bookings.length }];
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

        const userCount = db.users.filter(u => u.role === 'user').length;
        const staffCount = db.users.filter(u => u.role === 'staff').length;
        const lostCount = db.lostItems.filter(i => (i.type || '').toUpperCase() === 'LOST').length;
        const foundCount = db.lostItems.filter(i => (i.type || '').toUpperCase() === 'FOUND').length;
        const solvedCount = db.lostItems.filter(i => {
            const st = (i.status || '').toLowerCase();
            return st === 'closed' || st === 'returned' || st === 'resolved' || st === 'solved' || st === 'matched';
        }).length;
        const openCount = db.lostItems.filter(i => {
            const st = (i.status || '').toLowerCase();
            return st === 'open' || st === 'investigating' || !st;
        }).length;

        res.json({
            success: true,
            data: {
                active_trains: trainRows[0].count || db.trains.length,
                total_bookings: bookingRows[0].count || db.bookings.length,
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
        const db = getDB();
        const solvedCount = db.lostItems.filter(i => {
            const st = (i.status || '').toLowerCase();
            return st === 'closed' || st === 'returned' || st === 'resolved' || st === 'solved' || st === 'matched';
        }).length;
        const openCount = db.lostItems.filter(i => {
            const st = (i.status || '').toLowerCase();
            return st === 'open' || st === 'investigating' || !st;
        }).length;
        res.json({
            success: true,
            data: {
                active_trains: db.trains.length,
                total_bookings: db.bookings.length,
                today_bookings: 0,
                today_revenue: 0,
                total_users: db.users.filter(u => u.role === 'user').length,
                total_staff: db.users.filter(u => u.role === 'staff').length,
                lost_reports: db.lostItems.filter(i => (i.type || '').toUpperCase() === 'LOST').length,
                found_reports: db.lostItems.filter(i => (i.type || '').toUpperCase() === 'FOUND').length,
                solved_cases: solvedCount,
                open_cases: openCount
            }
        });
    }
});

// 2. MANAGE TRAINS
router.get('/trains/all', auth, role('admin'), async (req, res) => {
    try {
        const db = getDB();
        const dbPool = require('../config/mysql').getPool ? require('../config/mysql').getPool() : pool;
        let trains = [];
        try {
            const [rows] = await dbPool.query('SELECT * FROM trains ORDER BY created_at DESC');
            if (rows) trains = rows;
        } catch (e) {}

        const map = new Map();
        db.trains.forEach(t => map.set(t.id.toString(), t));
        trains.forEach(t => map.set(t.id.toString(), {
            id: t.id.toString(),
            name: t.name,
            from_station: t.from_station,
            to_station: t.to_station,
            departure: t.departure,
            arrival: t.arrival,
            base_fare: t.base_fare || 0
        }));

        const formatted = Array.from(map.values()).map(t => ({
            id: t.id.toString(),
            trainNumber: t.id,
            name: t.name,
            fromStation: t.from_station,
            toStation: t.to_station,
            departure: t.departure,
            arrival: t.arrival,
            baseFare: t.base_fare || 0
        }));
        res.json({ success: true, data: formatted });
    } catch (e) {
        const db = getDB();
        const formatted = db.trains.map(t => ({
            id: t.id.toString(),
            trainNumber: t.id,
            name: t.name,
            fromStation: t.from_station,
            toStation: t.to_station,
            departure: t.departure,
            arrival: t.arrival,
            baseFare: t.base_fare || 0
        }));
        res.json({ success: true, data: formatted });
    }
});

router.post('/trains/add', auth, role('admin'), async (req, res) => {
    try {
        const db = getDB();
        const dbPool = require('../config/mysql').getPool ? require('../config/mysql').getPool() : pool;
        const { name, number, from, to, departure, arrival, baseFare } = req.body;
        if (!name || !number || !from || !to || !departure || !arrival) {
            return res.status(400).json({ success: false, message: 'All fields are required' });
        }

        const newTrain = { id: number.toString(), name, from_station: from, to_station: to, departure, arrival, base_fare: baseFare || 0 };
        db.trains.push(newTrain);
        saveDB();

        try {
            await dbPool.query(
                'INSERT INTO trains (id, name, from_station, to_station, departure, arrival) VALUES (?, ?, ?, ?, ?, ?)',
                [number, name, from, to, departure, arrival]
            );
        } catch (e) {}

        res.json({ success: true, data: { id: number, trainNumber: number, name, fromStation: from, toStation: to, departure, arrival, baseFare: baseFare || 0 } });
    } catch (e) {
        res.status(500).json({ success: false, message: e.message });
    }
});

router.put('/trains/:id', auth, role('admin'), async (req, res) => {
    try {
        const db = getDB();
        const dbPool = require('../config/mysql').getPool ? require('../config/mysql').getPool() : pool;
        const { name, number, from, to, departure, arrival, baseFare } = req.body;
        const idx = db.trains.findIndex(t => t.id === req.params.id);
        if (idx !== -1) {
            db.trains[idx] = { id: req.params.id, name, from_station: from, to_station: to, departure, arrival, base_fare: baseFare || 0 };
            saveDB();
        }
        try {
            await dbPool.query(
                'UPDATE trains SET name=?, from_station=?, to_station=?, departure=?, arrival=? WHERE id=?',
                [name, from, to, departure, arrival, req.params.id]
            );
        } catch (e) {}
        res.json({ success: true, message: 'Train updated' });
    } catch (e) {
        res.status(500).json({ success: false, message: e.message });
    }
});

router.delete('/trains/:id', auth, role('admin'), async (req, res) => {
    try {
        const db = getDB();
        const dbPool = require('../config/mysql').getPool ? require('../config/mysql').getPool() : pool;
        db.trains = db.trains.filter(t => t.id !== req.params.id);
        saveDB();
        try {
            await dbPool.query('DELETE FROM trains WHERE id = ?', [req.params.id]);
        } catch (e) {}
        res.json({ success: true, message: 'Train deleted' });
    } catch (e) {
        res.status(500).json({ success: false, message: e.message });
    }
});

// 3. MANAGE STAFF & USERS
router.post('/staff/add', auth, role('admin'), async (req, res) => {
    try {
        const db = getDB();
        const { name, email, phone, password } = req.body;
        if (!name || !email || !password) {
            return res.status(400).json({ success: false, message: 'Name, email and password are required' });
        }

        let existing = db.users.find(u => u.email === email);
        if (!existing && mongoose.connection.readyState === 1) {
            try {
                existing = await User.findOne({ email }).maxTimeMS(1500);
            } catch (e) {}
        }

        if (existing) {
            return res.status(400).json({ success: false, message: 'Email already registered' });
        }

        const hashedPassword = await bcrypt.hash(password, 10);
        const uid = 'staff_' + Math.random().toString(36).substr(2, 9);

        const newStaff = { uid, name, email, phone: phone || '', role: 'staff', staffStation: '', password: hashedPassword };
        db.users.push(newStaff);
        saveDB();

        if (mongoose.connection.readyState === 1) {
            try {
                const userDoc = new User({ uid, name, email, phone, password: hashedPassword, role: 'staff' });
                await userDoc.save();
            } catch (e) {}
        }

        const responseData = { ...newStaff };
        delete responseData.password;
        res.json({ success: true, data: responseData });
    } catch (e) {
        console.error('Add Staff Error:', e);
        res.status(500).json({ success: false, message: e.message });
    }
});

router.get('/staff', auth, role('admin'), async (req, res) => {
    try {
        const db = getDB();
        let memStaff = db.users.filter(u => u.role === 'staff').map(u => {
            const copy = { ...u };
            delete copy.password;
            return copy;
        });

        if (mongoose.connection.readyState === 1) {
            try {
                const dbStaff = await User.find({ role: 'staff' }, '-password').lean().maxTimeMS(1500);
                if (dbStaff && dbStaff.length > 0) {
                    const map = new Map();
                    memStaff.forEach(s => map.set(s.email, s));
                    dbStaff.forEach(s => map.set(s.email, s));
                    memStaff = Array.from(map.values());
                }
            } catch (e) {}
        }

        res.json({ success: true, data: memStaff });
    } catch (e) {
        const db = getDB();
        const memStaff = db.users.filter(u => u.role === 'staff').map(u => {
            const copy = { ...u };
            delete copy.password;
            return copy;
        });
        res.json({ success: true, data: memStaff });
    }
});

router.delete('/staff/:id', auth, role('admin'), async (req, res) => {
    try {
        const db = getDB();
        db.users = db.users.filter(u => u.uid !== req.params.id && u._id?.toString() !== req.params.id);
        saveDB();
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
        const db = getDB();
        let memUsers = db.users.filter(u => u.role === 'user').map(u => {
            const copy = { ...u };
            delete copy.password;
            return copy;
        });

        if (mongoose.connection.readyState === 1) {
            try {
                const dbUsers = await User.find({ role: 'user' }, '-password').lean().maxTimeMS(1500);
                if (dbUsers && dbUsers.length > 0) {
                    const map = new Map();
                    memUsers.forEach(u => map.set(u.email, u));
                    dbUsers.forEach(u => map.set(u.email, u));
                    memUsers = Array.from(map.values());
                }
            } catch (e) {}
        }

        res.json({ success: true, data: memUsers });
    } catch (e) {
        const db = getDB();
        const memUsers = db.users.filter(u => u.role === 'user').map(u => {
            const copy = { ...u };
            delete copy.password;
            return copy;
        });
        res.json({ success: true, data: memUsers });
    }
});

router.delete('/users/:id', auth, role('admin'), async (req, res) => {
    try {
        const db = getDB();
        db.users = db.users.filter(u => u.uid !== req.params.id && u._id?.toString() !== req.params.id);
        saveDB();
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
        const db = getDB();
        const { staffUid, trainNumber } = req.body;
        if (!staffUid || !trainNumber) {
            return res.status(400).json({ success: false, message: 'Staff UID and Train Number are required' });
        }

        let staff = db.users.find(u => u.uid === staffUid && u.role === 'staff');
        if (staff) {
            staff.staffStation = trainNumber;
            saveDB();
        } else {
            staff = { uid: staffUid, name: 'Staff Member', staffStation: trainNumber };
            db.users.push(staff);
            saveDB();
        }

        if (mongoose.connection.readyState === 1) {
            try {
                await User.findOneAndUpdate(
                    { uid: staffUid, role: 'staff' },
                    { staffStation: trainNumber },
                    { new: true }
                ).maxTimeMS(1500);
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
        const db = getDB();
        const dbPool = require('../config/mysql').getPool ? require('../config/mysql').getPool() : pool;
        let bookings = db.bookings;
        try {
            const [rows] = await dbPool.query(`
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
            `);
            if (rows && rows.length > 0) bookings = rows;
        } catch (e) {}
        res.json({ success: true, data: bookings });
    } catch (e) {
        const db = getDB();
        res.json({ success: true, data: db.bookings });
    }
});

// 5. LOST & FOUND - Full admin control
router.get('/lost-found', auth, role('admin', 'staff'), async (req, res) => {
    try {
        const db = getDB();
        const { status, type } = req.query;
        let items = db.lostItems;

        if (mongoose.connection.readyState === 1) {
            try {
                const filter = {};
                if (status && status !== 'ALL') filter.status = status;
                if (type && type !== 'ALL')   filter.type   = type;

                const dbItems = await LostItem.find(filter).sort({ createdAt: -1 }).maxTimeMS(1500);
                if (dbItems && dbItems.length > 0) items = dbItems;
            } catch (e) {}
        }
        res.json({ success: true, data: items });
    } catch (e) {
        const db = getDB();
        res.json({ success: true, data: db.lostItems });
    }
});

router.put('/lost-found/:id', auth, role('admin'), async (req, res) => {
    try {
        const db = getDB();
        const { status, adminNote } = req.body;
        let item = db.lostItems.find(i => i._id?.toString() === req.params.id || i.id === req.params.id);
        if (!item) {
            item = { _id: req.params.id, status: status || 'OPEN', staffNotes: [] };
            db.lostItems.push(item);
        }
        if (status) item.status = status;
        if (adminNote) {
            item.staffNotes = item.staffNotes || [];
            item.staffNotes.push({ note: adminNote, timestamp: new Date() });
        }
        saveDB();

        if (mongoose.connection.readyState === 1) {
            try {
                const update = { updatedAt: new Date() };
                if (status) update.status = status;
                if (adminNote) {
                    update.$push = {
                        staffNotes: { staffId: 'admin', note: adminNote, timestamp: new Date() }
                    };
                }
                await LostItem.findByIdAndUpdate(req.params.id, update, { new: true }).maxTimeMS(1500);
            } catch (e) {}
        }
        res.json({ success: true, data: item });
    } catch (e) {
        res.status(500).json({ success: false, message: e.message });
    }
});

router.delete('/lost-found/:id', auth, role('admin'), async (req, res) => {
    try {
        const db = getDB();
        db.lostItems = db.lostItems.filter(i => i._id?.toString() !== req.params.id && i.id !== req.params.id);
        saveDB();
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

        let dailyBookings = [];
        let topTrains = [];
        try {
            const [dbDaily] = await dbPool.query(`
                SELECT DATE(booked_at) as date, COUNT(*) as count, COALESCE(SUM(fare),0) as revenue
                FROM bookings WHERE booked_at >= DATE_SUB(NOW(), INTERVAL 7 DAY)
                GROUP BY DATE(booked_at) ORDER BY date ASC
            `);
            if (dbDaily) dailyBookings = dbDaily;
        } catch (e) {}

        try {
            const [dbTop] = await dbPool.query(`
                SELECT t.name, t.id as train_number, COUNT(b.id) as bookings
                FROM trains t LEFT JOIN bookings b ON b.train_id = t.id
                GROUP BY t.id ORDER BY bookings DESC LIMIT 5
            `);
            if (dbTop) topTrains = dbTop;
        } catch (e) {}

        res.json({ success: true, data: { dailyBookings, topTrains, lfStats: [] } });
    } catch (e) {
        res.json({ success: true, data: { dailyBookings: [], topTrains: [], lfStats: [] } });
    }
});

module.exports = router;
