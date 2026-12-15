const router = require('express').Router();
const auth = require('../middleware/auth');
const User = require('../models/mongo/User');

// UPDATE PROFILE
router.put('/update', auth, async (req, res) => {
    try {
        const { name, photoUrl, phone, gender, age } = req.body;
        const uid = req.user.uid;

        const updatedFields = {};
        if (name) updatedFields.name = name;
        if (photoUrl) updatedFields.photoUrl = photoUrl;
        if (phone) updatedFields.phone = phone;
        if (gender) updatedFields.gender = gender;
        if (age) updatedFields.age = parseInt(age);

        const updatedUser = await User.findOneAndUpdate(
            { uid: uid },
            { $set: updatedFields },
            { new: true }
        );

        if (!updatedUser) {
            return res.status(404).json({ success: false, message: "User not found" });
        }

        res.json({
            success: true,
            data: updatedUser,
            message: "Profile updated successfully"
        });
    } catch (e) {
        res.status(500).json({ success: false, message: e.message });
    }
});

module.exports = router;
