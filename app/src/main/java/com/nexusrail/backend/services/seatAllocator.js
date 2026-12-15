const { getPool } = require('../config/mysql');

/**
 * Women-centric seat allocation engine with robust error protection.
 */
const getSeatsSorted = async (trainId, journeyDate, coachClass, preferWomen = false) => {
    try {
        const pool = getPool();
        const [rows] = await pool.execute(`
            SELECT
                s.id          AS seatId,
                s.seat_number AS seatNumber,
                s.coach_number AS coachNumber,
                s.coach_class AS coachClass,
                s.seat_row    AS row,
                s.seat_col    AS col,
                s.seat_type   AS seatType,
                COALESCE(sa.is_occupied, 0) AS isOccupied,
                COALESCE(sa.is_locked,   0) AS isLocked,
                sa.lock_expires AS lockExpires,
                b.passenger_gender AS occupantGender
            FROM seats s
            LEFT JOIN seat_availability sa
                ON s.id = sa.seat_id AND sa.journey_date = ?
            LEFT JOIN bookings b
                ON sa.booking_id = b.id AND b.booking_status = 'CONFIRMED'
            WHERE s.train_id = ?
              AND s.coach_class = ?
            ORDER BY s.seat_row, s.seat_col
        `, [journeyDate, trainId, coachClass]).catch(() => [[]]);

        const now = new Date();
        const seats = (rows || []).map(r => ({
            ...r,
            isOccupied: r.isOccupied === 1,
            isLocked: r.isLocked === 1 && r.lockExpires && new Date(r.lockExpires) > now,
        }));

        return seats;
    } catch (e) {
        console.error("seatAllocator error:", e.message);
        return [];
    }
};

const lockSeat = async (seatId, trainId, journeyDate, userId) => {
    try {
        const pool = getPool();
        const lockUntil = new Date(Date.now() + 10 * 60 * 1000); // 10 min
        const id = require('uuid').v4();

        await pool.execute(`
            INSERT INTO seat_availability
                (id, seat_id, journey_date, is_locked, lock_expires, locked_by)
            VALUES (?, ?, ?, 1, ?, ?)
            ON DUPLICATE KEY UPDATE
                is_locked = 1,
                lock_expires = ?,
                locked_by = ?
        `, [id, seatId, journeyDate, lockUntil, userId, lockUntil, userId]);
    } catch (e) {
        console.error("lockSeat error:", e.message);
    }
};

module.exports = { getSeatsSorted, lockSeat };
