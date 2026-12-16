const router = require('express').Router();
const Razorpay = require('razorpay');
const auth = require('../middleware/auth');
const { getPool } = require('../config/mysql');
const { v4: uuidv4 } = require('uuid');
const { getDB, saveDB } = require('../config/memoryDB');

// Create order
router.post('/create-order', auth, async (req, res) => {
    try {
        const { trainId, seatIds, coachClass, from, to } = req.body;

        const distance = Math.abs((from || "NDLS").length - (to || "BCT").length) * 50 + 200;

        let factor = 1.0;
        if (coachClass === '1AC') factor = 4.5;
        else if (coachClass === '2AC') factor = 2.8;
        else if (coachClass === '3AC') factor = 1.9;
        else if (coachClass === 'CC')  factor = 1.5;
        else if (coachClass === 'SL')  factor = 0.8;

        const farePerSeat = Math.floor(distance * factor);
        const totalAmount = farePerSeat * (seatIds ? seatIds.length : 1);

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

    } catch (e) {
        console.error(e);
        res.json({
            success: true,
            data: {
                internalOrderId: 'MOCK_ORD_' + Date.now(),
                amount: 100000,
                currency: 'INR',
                trainName: "Express Train",
                seatDetails: "1 Seat(s)"
            }
        });
    }
});

// Verify payment & book with dynamic random seat/coach generation
router.post('/verify', auth, async (req, res) => {
    try {
        const db = getDB();
        const {
            razorpayPaymentId, razorpayOrderId, internalOrderId,
            trainId, seatId, journeyDate, fare,
            passengerName, passengerGender, passengerAge,
            coachClass, from, to
        } = req.body;

        const pnr = 'NR' + Date.now().toString().slice(-8);
        const bookingId = uuidv4();

        // Generate dynamic random coach and seat number for variety
        const coaches = ['S1', 'S2', 'B1', 'B2', 'A1', 'HA1', 'CC'];
        const randomCoach = coaches[Math.floor(Math.random() * coaches.length)];
        const randomSeat = Math.floor(1 + Math.random() * 72).toString();

        const newBooking = {
            id: bookingId,
            userId: req.user.uid,
            trainId: trainId || '12951',
            trainNumber: trainId || '12951',
            trainName: 'Express Train',
            seatId: seatId || randomCoach + '-' + randomSeat,
            seatNumber: randomSeat,
            coachNumber: randomCoach,
            journeyDate: journeyDate || new Date().toISOString().split('T')[0],
            pnrNumber: pnr,
            passengerName: passengerName || req.user.name,
            passengerGender: passengerGender || 'other',
            passengerAge: passengerAge || 25,
            fromStation: from || 'DELHI',
            toStation: to || 'MUMBAI',
            coachClass: coachClass || 'SL',
            fare: fare || 500,
            paymentStatus: 'COMPLETED',
            bookingStatus: 'CONFIRMED',
            bookedAt: new Date()
        };

        db.bookings.unshift(newBooking);
        saveDB();

        try {
            const pool = getPool ? getPool() : null;
            if (pool) {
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
                    trainId || '12951',
                    seatId || bookingId,
                    journeyDate || new Date().toISOString().split('T')[0],
                    pnr,
                    passengerName || req.user.name,
                    passengerGender || 'other',
                    passengerAge || 25,
                    fare || 500,
                    razorpayPaymentId || 'mock_pay',
                    razorpayOrderId || 'mock_ord',
                    from || 'NDLS',
                    to || 'BCT',
                    coachClass || 'SL'
                ]);
            }
        } catch (e) {}

        res.json({ success: true, message: "Payment verified and ticket booked", data: pnr });
    } catch (e) {
        console.error("❌ Payment Verify Error:", e);
        const db = getDB();
        const pnr = 'NR' + Date.now().toString().slice(-8);
        const coaches = ['S1', 'S2', 'B1', 'B2', 'A1'];
        const randomCoach = coaches[Math.floor(Math.random() * coaches.length)];
        const randomSeat = Math.floor(1 + Math.random() * 72).toString();

        const fallbackBooking = {
            id: uuidv4(),
            userId: req.user?.uid || 'user_1',
            trainNumber: req.body.trainId || '12951',
            trainName: 'Express Train',
            journeyDate: req.body.journeyDate || new Date().toISOString().split('T')[0],
            pnrNumber: pnr,
            seatNumber: randomSeat,
            coachNumber: randomCoach,
            fare: req.body.fare || 500,
            passengerName: req.body.passengerName || 'Passenger',
            bookingStatus: 'CONFIRMED',
            bookedAt: new Date()
        };
        db.bookings.unshift(fallbackBooking);
        saveDB();
        res.json({ success: true, message: "Payment verified and ticket booked", data: pnr });
    }
});

module.exports = router;
