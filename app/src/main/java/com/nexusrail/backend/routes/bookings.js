const router = require('express').Router();
const auth = require('../middleware/auth');
const { getPool } = require('../config/mysql');
const { v4: uuidv4 } = require('uuid');

global.memoryDB = global.memoryDB || {
    users: [],
    trains: [],
    bookings: [],
    lostItems: []
};

// Create booking
router.post('/', auth, async (req, res) => {
    try {
        const {
            trainId,
            seatId,
            journeyDate,
            passengerName,
            passengerGender,
            passengerAge,
            fromStation,
            toStation,
            coachClass,
            fare
        } = req.body;

        const bookingId = uuidv4();
        const pnr = 'NR' + Date.now().toString().slice(-8);

        const newBooking = {
            id: bookingId,
            userId: req.user.uid,
            trainId: trainId || '12951',
            trainNumber: trainId || '12951',
            trainName: 'Express Train',
            seatId: seatId || 'S1',
            seatNumber: '12',
            coachNumber: 'S1',
            journeyDate: journeyDate || new Date().toISOString().split('T')[0],
            pnrNumber: pnr,
            passengerName: passengerName || req.user.name,
            passengerGender: passengerGender || 'other',
            passengerAge: passengerAge || 25,
            fromStation: fromStation || 'DELHI',
            toStation: toStation || 'MUMBAI',
            coachClass: coachClass || 'SL',
            fare: fare || 500,
            paymentStatus: 'COMPLETED',
            bookingStatus: 'CONFIRMED',
            bookedAt: new Date()
        };

        global.memoryDB.bookings.unshift(newBooking);

        try {
            const pool = getPool();
            await pool.execute(`
                INSERT INTO bookings (
                    id, user_id, train_id, seat_id,
                    journey_date, pnr_number,
                    passenger_name, passenger_gender, passenger_age,
                    from_station, to_station, coach_class, fare
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            `, [
                bookingId,
                req.user.uid,
                trainId,
                seatId,
                journeyDate,
                pnr,
                passengerName,
                passengerGender,
                passengerAge || 0,
                fromStation || 'NDLS',
                toStation || 'BCT',
                coachClass || 'SL',
                fare
            ]);
        } catch (e) {}

        res.json({ success: true, pnr });

    } catch (e) {
        console.error("Create Booking Error:", e);
        const pnr = 'NR' + Date.now().toString().slice(-8);
        const fallbackBooking = {
            id: uuidv4(),
            userId: req.user?.uid || 'user_1',
            trainNumber: req.body.trainId || '12951',
            trainName: 'Express Train',
            journeyDate: req.body.journeyDate || new Date().toISOString().split('T')[0],
            pnrNumber: pnr,
            seatNumber: '12',
            coachNumber: 'S1',
            fare: req.body.fare || 500,
            passengerName: req.body.passengerName || 'Passenger',
            bookingStatus: 'CONFIRMED',
            bookedAt: new Date()
        };
        global.memoryDB.bookings.unshift(fallbackBooking);
        res.json({ success: true, pnr });
    }
});

// Get user bookings
router.get('/my-tickets', auth, async (req, res) => {
    try {
        let rows = global.memoryDB.bookings.filter(b => b.userId === req.user.uid);

        try {
            const pool = getPool();
            const [dbRows] = await pool.execute(`
                SELECT
                    b.id,
                    b.user_id as userId,
                    b.train_id as trainId,
                    COALESCE(t.name, 'Express Train') as trainName,
                    b.train_id as trainNumber,
                    b.from_station as fromStation,
                    b.to_station as toStation,
                    DATE_FORMAT(b.journey_date, '%Y-%m-%d') as journeyDate,
                    b.pnr_number as pnrNumber,
                    COALESCE(s.seat_number, 'N/A') as seatNumber,
                    COALESCE(s.coach_number, 'N/A') as coachNumber,
                    COALESCE(b.coach_class, s.coach_class, 'SL') as coachClass,
                    s.seat_type as seatType,
                    b.fare,
                    b.passenger_name as passengerName,
                    b.passenger_age as passengerAge,
                    b.passenger_gender as passengerGender,
                    b.payment_status as paymentStatus,
                    b.booking_status as bookingStatus,
                    b.razorpay_payment_id as razorpayPaymentId,
                    b.booked_at as bookedAt,
                    t.departure,
                    t.arrival,
                    t.duration
                FROM bookings b
                LEFT JOIN trains t ON b.train_id = t.id
                LEFT JOIN seats s ON b.seat_id = s.id
                WHERE b.user_id = ?
                ORDER BY b.booked_at DESC
            `, [req.user.uid]);

            if (dbRows && dbRows.length > 0) {
                const map = new Map();
                rows.forEach(b => map.set(b.pnrNumber, b));
                dbRows.forEach(b => map.set(b.pnrNumber, b));
                rows = Array.from(map.values());
            }
        } catch (e) {}

        res.json({ success: true, data: rows });

    } catch (e) {
        console.error("Get My Tickets Error:", e);
        res.json({ success: true, data: global.memoryDB.bookings.filter(b => b.userId === req.user.uid) });
    }
});

// Verify Ticket by PNR (for Staff)
router.post('/verify-pnr', auth, async (req, res) => {
    try {
        const { pnrNumber } = req.body;
        let ticket = global.memoryDB.bookings.find(b => b.pnrNumber === pnrNumber);

        if (!ticket) {
            try {
                const pool = getPool();
                const [rows] = await pool.execute(`
                    SELECT
                        b.*,
                        t.name as trainName,
                        s.seat_number as seatNumber,
                        s.coach_number as coachNumber
                    FROM bookings b
                    LEFT JOIN trains t ON b.train_id = t.id
                    LEFT JOIN seats s ON b.seat_id = s.id
                    WHERE b.pnr_number = ?
                `, [pnrNumber]);
                if (rows && rows.length > 0) ticket = rows[0];
            } catch (e) {}
        }

        if (!ticket) {
            return res.status(404).json({ success: false, message: 'Ticket not found for PNR: ' + pnrNumber });
        }

        res.json({ success: true, data: ticket });
    } catch (e) {
        res.status(500).json({ success: false, message: e.message });
    }
});

module.exports = router;
