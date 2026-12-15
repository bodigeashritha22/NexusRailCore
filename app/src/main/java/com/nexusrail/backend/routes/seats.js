const router = require('express').Router();

// MATCHING ANDROID: @GET("seats/{trainId}/{date}/{coachClass}")
router.get('/:trainId/:date/:coachClass', (req, res) => {
    const { trainId, date, coachClass } = req.params;
    const { preferWomen } = req.query;

    let seats = [];
    // Generate 42 seats
    for (let i = 1; i <= 42; i++) {
        const isWomenSafe = (i % 7 === 1);
        const isOccupied = (i % 6 === 0);
        // Every 12th seat is occupied by a woman
        const occupantGender = (i % 12 === 0) ? "female" : (isOccupied ? "male" : null);

        seats.push({
            seatId: `${trainId}_${coachClass}_${i}`,
            seatNumber: `${i}`,
            coachNumber: "A1",
            occupied: isOccupied,
            locked: false,
            seatType: isWomenSafe ? "WOMEN_PREFERRED" : "GENERAL",
            occupantGender: occupantGender,
            isWomenSafe: isWomenSafe
        });
    }

    if (preferWomen === 'true') {
        // Filter: only show seats where occupant is female OR the seat is a women-preferred/reserved seat
        // User requested: "show only the seats which are booked by women already"
        seats = seats.filter(s => s.occupantGender === 'female');
    }

    res.json({ success: true, data: seats });
});

router.post('/lock', (req, res) => {
    res.json({ success: true, message: "Seat locked" });
});

module.exports = router;
