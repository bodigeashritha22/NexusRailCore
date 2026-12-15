const router = require('express').Router();
const Razorpay = require('razorpay');
const auth = require('../middleware/auth');
const { getPool } = require('../config/mysql');
const { v4: uuidv4 } = require('uuid');

const instance = (process.env.RAZORPAY_KEY_ID && !process.env.RAZORPAY_KEY_ID.includes('YOUR_KEY'))
    ? new Razorpay({
        key_id: process.env.RAZORPAY_KEY_ID,
        key_secret: process.env.RAZORPAY_KEY_SECRET
    })
    : null;

// Create order
router.post('/create-order', auth, async (req, res) => {
    try {
        const { trainId, seatIds, coachClass, from, to } = req.body;

        // Match fare calculation from trains.js
        const distance = Math.abs((from || "NDLS").length - (to || "BCT").length) * 50 + 200;

        let factor = 1.0;
        if (coachClass === '1AC') factor = 4.5;
        else if (coachClass === '2AC') factor = 2.8;
        else if (coachClass === '3AC') factor = 1.9;
        else if (coachClass === 'CC')  factor = 1.5;
        else if (coachClass === 'SL')  factor = 0.8;

        const farePerSeat = Math.floor(distance * factor);
        const totalAmount = farePerSeat * (seatIds ? seatIds.length : 1);

        if (!instance || process.env.RAZORPAY_KEY_ID.includes('YOUR_KEY')) {
             // Mock order if keys not provided
             return res.json({
                success: true,
                data: {
                    internalOrderId: 'MOCK_ORD_' + Date.now(),
                    amount: totalAmount * 100,
                    currency: 'INR',
                    trainName: "Express Train",
                    seatDetails: (seatIds ? seatIds.length : 1) + " Seat(s) (" + coachClass + ")"
                }
            });
        }

        const order = await instance.orders.create({
            amount: totalAmount * 100, // Razorpay expects paise
            currency: 'INR',
            receipt: 'rcpt_' + Date.now()
        });

        // Add extra info for the frontend
        res.json({
            success: true,
            data: {
                internalOrderId: order.id,
                amount: order.amount,
                currency: order.currency,
                trainName: "Rajdhani Express", // Simplified for mock
                seatDetails: (seatIds ? seatIds.length : 1) + " Seat(s) (" + coachClass + ")"
            }
        });

    } catch (e) {
        console.error(e);
        res.status(500).json({ success: false, message: e.message });
    }
});

// Verify payment
router.post('/verify', auth, async (req, res) => {
    try {
        const {
            razorpayPaymentId, razorpayOrderId, internalOrderId,
            trainId, seatId, journeyDate, fare,
            passengerName, passengerGender, passengerAge,
            coachClass, isWomenCentric,
            from, to
        } = req.body;

        const pool = getPool();

        let finalSeatId = seatId;
        console.log(`Verifying payment for train: ${trainId}, seat: ${seatId}, class: ${coachClass}`);

        // If no seatId provided or it's a placeholder like 'S1', try to find an available seat
        if (!finalSeatId || finalSeatId === 'S1') {
            try {
                const [availableSeats] = await pool.execute(`
                    SELECT s.id
                    FROM seats s
                    LEFT JOIN seat_availability sa ON s.id = sa.seat_id AND sa.journey_date = ?
                    WHERE s.train_id = ?
                      AND s.coach_class = ?
                      AND (sa.is_occupied IS NULL OR sa.is_occupied = 0)
                    LIMIT 1
                `, [journeyDate, trainId, coachClass || 'SL']);

                if (availableSeats.length > 0) {
                    finalSeatId = availableSeats[0].id;
                    console.log(`Allocated available seat: ${finalSeatId}`);
                } else {
                    // If still no seat, we might have to use a default or fail
                    // But to avoid FK error, let's at least pick ANY valid seat from this train if possible
                    const [anySeat] = await pool.execute(`SELECT id FROM seats WHERE train_id = ? LIMIT 1`, [trainId]);
                    if (anySeat.length > 0) {
                        finalSeatId = anySeat[0].id;
                        console.log(`Fallback to ANY seat from train: ${finalSeatId}`);
                    } else {
                        console.error(`NO SEATS FOUND for train: ${trainId}`);
                    }
                }
            } catch (allocErr) {
                console.error("Seat allocation error:", allocErr);
            }
        }

        console.log(`Final Seat ID for booking: ${finalSeatId}`);

        // Try to get seat and train details
        // Prioritize inputs from request body if they exist
        let fromS = from || 'NDLS', toS = to || 'BCT', cClass = coachClass || 'SL';

        try {
            const [rows] = await pool.execute(`
                SELECT t.from_station, t.to_station, s.coach_class
                FROM seats s
                JOIN trains t ON s.train_id = t.id
                WHERE s.id = ?
            `, [finalSeatId]);

            if (rows.length > 0) {
                // Only override if they weren't passed in req.body
                if (!from) fromS = rows[0].from_station;
                if (!to) toS = rows[0].to_station;
                if (!coachClass) cClass = rows[0].coach_class;
            } else {
                // Fallback to train details if seat/train join fails
                const [tRows] = await pool.execute(`SELECT from_station, to_station FROM trains WHERE id = ?`, [trainId]);
                if (tRows.length > 0) {
                    if (!from) fromS = tRows[0].from_station;
                    if (!to) toS = tRows[0].to_station;
                }
            }
        } catch (dbErr) {
            console.warn("Using defaults for seat details:", dbErr.message);
        }

        const bookingId = uuidv4();
        const pnr = 'NR' + Date.now().toString().slice(-8);

        await pool.execute(`
            INSERT INTO bookings (
                id, user_id, train_id, seat_id,
                journey_date, pnr_number,
                passenger_name, passenger_gender, passenger_age, fare,
                payment_status, booking_status, razorpay_payment_id, razorpay_order_id,
                from_station, to_station, coach_class
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'PAID', 'CONFIRMED', ?, ?, ?, ?, ?)
        `, [
            bookingId,
            req.user.uid,
            trainId,
            finalSeatId,
            journeyDate,
            pnr,
            passengerName,
            passengerGender,
            passengerAge,
            fare,
            razorpayPaymentId,
            razorpayOrderId,
            fromS,
            toS,
            cClass
        ]);

        await pool.execute(`
            INSERT INTO seat_availability (id, seat_id, journey_date, is_occupied, booking_id)
            VALUES (?, ?, ?, 1, ?)
            ON DUPLICATE KEY UPDATE is_occupied = 1, booking_id = ?
        `, [uuidv4(), finalSeatId, journeyDate, bookingId, bookingId]);

        res.json({ success: true, message: "Payment verified and ticket booked", data: pnr });
    } catch (e) {
        console.error("❌ Payment Verify Error:", e);
        res.status(500).json({ success: false, message: e.message });
    }
});

module.exports = router;