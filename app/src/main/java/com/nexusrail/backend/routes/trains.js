const router = require('express').Router();
const { pool } = require('../config/mysql');
const { getDB, saveDB } = require('../config/memoryDB');

// SEARCH TRAINS - Strict matching with Admin-added data + memoryDB fallback
router.get('/search', async (req, res) => {
    const { from, to, date } = req.query;
    try {
        const db = getDB();
        let trains = [];

        try {
            const dbPool = require('../config/mysql').getPool();
            const [rows] = await dbPool.query(
                'SELECT * FROM trains WHERE from_station = ? AND to_station = ?',
                [from, to]
            );
            if (rows && rows.length > 0) trains = rows;
        } catch (e) {}

        // Combine with memoryDB trains matching from/to
        const memMatch = db.trains.filter(t =>
            (!from || t.from_station.toLowerCase().includes(from.toLowerCase())) &&
            (!to || t.to_station.toLowerCase().includes(to.toLowerCase()))
        );

        const map = new Map();
        memMatch.forEach(t => map.set(t.id.toString(), t));
        trains.forEach(t => map.set(t.id.toString(), {
            id: t.id.toString(),
            name: t.name,
            from_station: t.from_station,
            to_station: t.to_station,
            departure: t.departure,
            arrival: t.arrival,
            base_fare: t.base_fare || 500
        }));

        const finalTrains = Array.from(map.values());

        if (finalTrains.length === 0) {
            // Return all trains if exact route not found so user always sees trains
            const allFormatted = db.trains.map(t => ({
                id: t.id.toString(),
                trainNumber: t.id,
                name: t.name,
                fromStation: t.from_station,
                toStation: t.to_station,
                departure: t.departure,
                arrival: t.arrival,
                baseFare: t.base_fare || 500,
                availableSeats: 60,
                classes: [
                    { type: "SL", fare: (t.base_fare || 500), available: 30 },
                    { type: "3AC", fare: (t.base_fare || 500) * 2, available: 20 },
                    { type: "2AC", fare: (t.base_fare || 500) * 3, available: 10 }
                ]
            }));
            return res.json({ success: true, data: allFormatted });
        }

        const formattedTrains = finalTrains.map(t => ({
            id: t.id.toString(),
            trainNumber: t.id,
            name: t.name,
            fromStation: t.from_station,
            toStation: t.to_station,
            departure: t.departure,
            arrival: t.arrival,
            baseFare: t.base_fare || 500,
            availableSeats: 60,
            classes: [
                { type: "SL", fare: (t.base_fare || 500), available: 30 },
                { type: "3AC", fare: (t.base_fare || 500) * 2, available: 20 },
                { type: "2AC", fare: (t.base_fare || 500) * 3, available: 10 }
            ]
        }));

        res.json({ success: true, data: formattedTrains });
    } catch (e) {
        const db = getDB();
        const allFormatted = db.trains.map(t => ({
            id: t.id.toString(),
            trainNumber: t.id,
            name: t.name,
            fromStation: t.from_station,
            toStation: t.to_station,
            departure: t.departure,
            arrival: t.arrival,
            baseFare: t.base_fare || 500,
            availableSeats: 60,
            classes: [
                { type: "SL", fare: (t.base_fare || 500), available: 30 },
                { type: "3AC", fare: (t.base_fare || 500) * 2, available: 20 },
                { type: "2AC", fare: (t.base_fare || 500) * 3, available: 10 }
            ]
        }));
        res.json({ success: true, data: allFormatted });
    }
});

router.get('/:trainId/live', (req, res) => {
    res.json({ success: true, data: { station: "Central Station", nextStation: "Terminus", delay: "On Time" } });
});

// GET ASSIGNED TRAIN (For Staff)
router.get('/assigned', require('../middleware/auth'), require('../middleware/roleCheck')('staff'), async (req, res) => {
    try {
        const User = require('../models/mongo/User');
        const db = getDB();
        const user = db.users.find(u => u.uid === req.user.uid) || await User.findOne({ uid: req.user.uid });

        if (!user || !user.staffStation) {
            return res.status(404).json({ success: false, message: 'No train assigned to this staff member' });
        }

        const train = db.trains.find(t => t.id.toString() === user.staffStation.toString());
        if (train) {
            return res.json({
                success: true,
                data: {
                    id: train.id.toString(),
                    trainNumber: train.id,
                    name: train.name,
                    fromStation: train.from_station,
                    toStation: train.to_station,
                    departure: train.departure,
                    arrival: train.arrival,
                    baseFare: train.base_fare || 500
                }
            });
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
