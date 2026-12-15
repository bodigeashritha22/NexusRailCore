const { getPool } = require('../config/mysql');

/**
 * Women-centric seat allocation engine.
 * When a female passenger requests women-preferred seats:
 *   1. Scores each available seat by how many nearby confirmed female passengers exist.
 *   2. WOMEN_RESERVED seats score highest.
 *   3. Seats adjacent to confirmed women score higher than isolated seats.
 *   4. Returns seats sorted by safety score descending.
 */
const getSeatsSorted = async (trainId, journeyDate, coachClass, preferWomen = false) => {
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
    `, [journeyDate, trainId, coachClass]);

    // Expire stale locks
    const now = new Date();
    const seats = rows.map(r => ({
        ...r,
        isOccupied: r.isOccupied === 1,
        isLocked: r.isLocked === 1
            && r.lockExpires && new Date(r.lockExpires) > now,
    }));

    if (!preferWomen) return seats;

    // Build a lookup: seatId → passenger gender
    const genderMap = {};
    seats.forEach(s => { if (s.occupantGender) genderMap[s.seatId] = s.occupantGender; });

    // Score each seat
    const scored = seats.map(seat => {
        if (seat.isOccupied || seat.isLocked) return { ...seat, womenScore: -1 };

        let score = 0;

        // WOMEN_RESERVED gets highest priority
        if (seat.seatType === 'WOMEN_RESERVED') score += 100;
        else if (seat.seatType === 'WOMEN_PREFERRED') score += 50;

        // Count adjacent seats occupied by women
        const neighbours = seats.filter(other =>
            other.seatId !== seat.seatId &&
            Math.abs(other.row - seat.row) <= 1 &&
            Math.abs(other.col - seat.col) <= 1
        );

        const nearbyWomen = neighbours.filter(n =>
            n.occupantGender === 'female' && n.isOccupied).length;

        score += nearbyWomen * 20;

        // Penalise seats adjacent to male-only groups
        const nearbyMenOnly = neighbours.filter(n =>
            n.occupantGender === 'male' && n.isOccupied).length;
        if (nearbyMenOnly > 0 && nearbyWomen === 0) score -= 30;

        return { ...seat, womenScore: score, nearbyWomenCount: nearbyWomen };
    });

    // Sort available seats by score desc, occupied/locked stay in place
    return scored.sort((a, b) => {
        if (a.womenScore < 0 && b.womenScore < 0) return 0;
        if (a.womenScore < 0) return 1;
        if (b.womenScore < 0) return -1;
        return b.womenScore - a.womenScore;
    });
};

const lockSeat = async (seatId, trainId, journeyDate, userId) => {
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
};

module.exports = { getSeatsSorted, lockSeat };