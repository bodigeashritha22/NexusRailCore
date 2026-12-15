const router = require('express').Router();
const { pool } = require('../config/mysql');

// SEARCH TRAINS - Strict matching with Admin-added data
router.get('/search', async (req, res) => {
    const { from, to, date } = req.query;
    try {
        const dbPool = require('../config/mysql').getPool();
        // We look for trains that MATCH the Admin's added 'from' and 'to' stations
        const [trains] = await dbPool.query(
            'SELECT * FROM trains WHERE from_station = ? AND to_station = ?',
            [from, to]
        );

        if (trains.length === 0) {
            return res.json({ success: true, data: [], message: "No train is scheduled for this route." });
        }

        // Add dynamic fares and classes for each found train
        const formattedTrains = trains.map(t => ({
            id: t.id.toString(),
            trainNumber: t.id, // Using id as train number since train_number column doesn't exist in table schema
            name: t.name,
            fromStation: t.from_station,
            toStation: t.to_station,
            departure: t.departure,
            arrival: t.arrival,
            baseFare: t.base_fare || 500, // Fallback if base_fare is missing
            availableSeats: 60, // Mock availability
            classes: [
                { type: "SL", fare: (t.base_fare || 500), available: 30 },
                { type: "3AC", fare: (t.base_fare || 500) * 2, available: 20 },
                { type: "2AC", fare: (t.base_fare || 500) * 3, available: 10 }
            ]
        }));

        res.json({ success: true, data: formattedTrains });
    } catch (e) {
        res.status(500).json({ success: false, message: e.message });
    }
});

router.get('/:trainId/live', (req, res) => {
    res.json({ success: true, data: { station: "Central Station", nextStation: "Terminus", delay: "On Time" } });
});

// GET ASSIGNED TRAIN (For Staff)
router.get('/assigned', require('../middleware/auth'), require('../middleware/roleCheck')('staff'), async (req, res) => {
    try {
        const User = require('../models/mongo/User');
        const user = await User.findOne({ uid: req.user.uid });

        if (!user || !user.staffStation) {
            return res.status(404).json({ success: false, message: 'No train assigned to this staff member' });
        }

        const dbPool = require('../config/mysql').getPool();
        const [trains] = await dbPool.query(
            'SELECT * FROM trains WHERE id = ?',
            [user.staffStation]
        );

        if (trains.length === 0) {
            return res.status(404).json({ success: false, message: 'Assigned train details not found' });
        }

        const t = trains[0];
        const formatted = {
            id: t.id.toString(),
            trainNumber: t.id,
            name: t.name,
            fromStation: t.from_station,
            toStation: t.to_station,
            departure: t.departure,
            arrival: t.arrival,
            baseFare: t.base_fare || 500
        };

        res.json({ success: true, data: formatted });
    } catch (e) {
        console.error("Get Assigned Train Error:", e);
        res.status(500).json({ success: false, message: e.message });
    }
});

module.exports = router;
