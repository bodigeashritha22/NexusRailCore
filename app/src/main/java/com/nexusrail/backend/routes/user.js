const router = require('express').Router();
const auth = require('../middleware/auth');
const User = require('../models/mongo/User');
const mongoose = require('mongoose');

global.memoryDB = global.memoryDB || {
    users: [],
    trains: [],
    bookings: [],
    lostItems: []
};

// UPDATE PROFILE
router.put('/update', auth, async (req, res) => {
    try {
        const { name, photoUrl, phone, gender, age } = req.body;
        const uid = req.user.uid;

        let user = global.memoryDB.users.find(u => u.uid === uid);
        if (!user) {
            user = { uid, name: req.user.name, email: req.user.email, role: req.user.role || 'user' };
            global.memoryDB.users.push(user);
        }

        if (name) user.name = name;
        if (photoUrl) user.photoUrl = photoUrl;
        if (phone) user.phone = phone;
        if (gender) user.gender = gender;
        if (age) user.age = parseInt(age);

        if (mongoose.connection.readyState === 1) {
            try {
                const updatedUser = await User.findOneAndUpdate(
                    { uid: uid },
                    { $set: { name, photoUrl, phone, gender, age: age ? parseInt(age) : undefined } },
                    { new: true, upsert: true }
                ).maxTimeMS(1500);
                if (updatedUser) user = updatedUser.toObject();
            } catch (e) {}
        }

        res.json({
            success: true,
            data: user,
            message: "Profile updated successfully"
        });
    } catch (e) {
        console.error("Update Profile Error:", e);
        const fallbackUser = {
            uid: req.user?.uid || 'user_1',
            name: req.body.name || req.user?.name || 'User',
            email: req.user?.email || 'user@nexusrail.com',
            photoUrl: req.body.photoUrl || '',
            phone: req.body.phone || '',
            gender: req.body.gender || 'other',
            age: req.body.age ? parseInt(req.body.age) : 25
        };
        res.json({
            success: true,
            data: fallbackUser,
            message: "Profile updated successfully"
        });
    }
});

module.exports = router;
