const router = require('express').Router();
const auth = require('../middleware/auth');
const { getPool } = require('../config/mysql');
const { v4: uuidv4 } = require('uuid');

// Create booking
router.post('/', auth, async (req, res) => {
    try {
        const pool = getPool();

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

        res.json({ success: true, pnr });

    } catch (e) {
        res.status(500).json({ success: false, message: e.message });
    }
});

// Get user bookings
router.get('/my-tickets', auth, async (req, res) => {
    try {
        const pool = getPool();

        // Use LEFT JOIN to ensure bookings show up even if master data (trains/seats) is missing in MySQL
        const [rows] = await pool.execute(`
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

        res.json({ success: true, data: rows });

    } catch (e) {
        console.error("Get My Tickets Error:", e);
        res.status(500).json({ success: false, message: e.message });
    }
});

// Verify Ticket by PNR (for Staff)
router.post('/verify-pnr', auth, async (req, res) => {
    try {
        const pool = getPool();
        const { pnrNumber } = req.body;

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

        if (rows.length === 0) {
            return res.status(404).json({ success: false, message: 'Ticket not found' });
        }

        const ticket = rows[0];
        // Map database fields to camelCase if needed by the model
        const data = {
            id: ticket.id,
            pnrNumber: ticket.pnr_number,
            passengerName: ticket.passenger_name,
            passengerAge: ticket.passenger_age,
            passengerGender: ticket.passenger_gender,
            trainName: ticket.trainName || 'Unknown Train',
            trainNumber: ticket.train_id,
            fromStation: ticket.from_station,
            toStation: ticket.to_station,
            coachNumber: ticket.coachNumber || 'N/A',
            seatNumber: ticket.seatNumber || 'N/A',
            coachClass: ticket.coach_class,
            bookingStatus: ticket.booking_status,
            journeyDate: ticket.journey_date,
            fare: ticket.fare,
            departure: ticket.departure,
            arrival: ticket.arrival,
            duration: ticket.duration
        };

        res.json({ success: true, data });
    } catch (e) {
        console.error("Verify PNR Error:", e);
        res.status(500).json({ success: false, message: e.message });
    }
});

// Cancel booking
router.post('/cancel/:pnrNumber', auth, async (req, res) => {
    try {
        const pool = getPool();
        const { pnrNumber } = req.params;

        const [rows] = await pool.execute(
            'SELECT id, seat_id, journey_date FROM bookings WHERE pnr_number = ? AND user_id = ?',
            [pnrNumber, req.user.uid]
        );

        if (rows.length === 0) {
            return res.status(404).json({ success: false, message: 'Ticket not found' });
        }

        const { id: bookingId, seat_id, journey_date } = rows[0];

        // Update booking status
        await pool.execute(
            'UPDATE bookings SET booking_status = "CANCELLED", payment_status = "REFUNDED" WHERE id = ?',
            [bookingId]
        );

        // Release seat availability
        await pool.execute(
            'UPDATE seat_availability SET is_occupied = 0, booking_id = NULL WHERE seat_id = ? AND journey_date = ?',
            [seat_id, journey_date]
        );

        res.json({ success: true, message: 'Ticket cancelled successfully' });
    } catch (e) {
        console.error("Cancel Ticket Error:", e);
        res.status(500).json({ success: false, message: e.message });
    }
});

// Update booking status (e.g., Mark Completed)
router.put('/update-status/:pnrNumber', auth, async (req, res) => {
    try {
        const pool = getPool();
        const { pnrNumber } = req.params;
        const { status } = req.body;

        const [result] = await pool.execute(
            'UPDATE bookings SET booking_status = ? WHERE pnr_number = ? AND user_id = ?',
            [status, pnrNumber, req.user.uid]
        );

        if (result.affectedRows === 0) {
            return res.status(404).json({ success: false, message: 'Ticket not found or unauthorized' });
        }

        res.json({ success: true, message: `Ticket status updated to ${status}` });
    } catch (e) {
        console.error("Update Status Error:", e);
        res.status(500).json({ success: false, message: e.message });
    }
});

module.exports = router;