const router = require('express').Router();
const jwt = require('jsonwebtoken');
const mongoose = require('mongoose');
const User = require('../models/mongo/User');
const OTP = require('../models/mongo/OTP');
const admin = require('../config/firebase');
const bcrypt = require('bcryptjs');

// Helper to normalize phone numbers
function normalizePhone(p) {
    if (!p) return '';
    let cleaned = p.trim().replace(/[\s\-\(\)]/g, '');
    if (cleaned.length === 10 && !cleaned.startsWith('+')) {
        return '+91' + cleaned;
    }
    return cleaned;
}

// IN-MEMORY FALLBACK STORE FOR OTP (guarantees OTP works even if MongoDB times out)
global.otpMemoryStore = global.otpMemoryStore || {};

// GENERATE CAPTCHA (Replaces SMS OTP)
router.post('/send-otp', async (req, res) => {
    try {
        const { phone } = req.body;
        if (!phone) {
            return res.status(400).json({ success: false, message: 'Phone number is required' });
        }

        const formattedPhone = normalizePhone(phone);
        const rawPhone = phone.trim();

        // Generate 6-digit Captcha code
        const captcha = Math.floor(100000 + Math.random() * 900000).toString();

        // Save to memory store
        global.otpMemoryStore[formattedPhone] = { otp: captcha, createdAt: Date.now() };
        global.otpMemoryStore[rawPhone] = { otp: captcha, createdAt: Date.now() };

        // Save to DB with timeout if connected
        if (mongoose.connection.readyState === 1) {
            try {
                await OTP.findOneAndUpdate(
                    { phone: formattedPhone },
                    { phone: formattedPhone, otp: captcha, createdAt: new Date() },
                    { upsert: true, new: true, maxTimeMS: 2000 }
                );
            } catch (dbErr) {}
        }

        console.log(`🔑 Generated Captcha for ${formattedPhone}: ${captcha}`);

        return res.json({
            success: true,
            message: 'Captcha generated successfully',
            data: captcha
        });
    } catch (e) {
        console.error("Generate Captcha Error:", e);
        const captcha = Math.floor(100000 + Math.random() * 900000).toString();
        if (req.body && req.body.phone) {
            global.otpMemoryStore[req.body.phone.trim()] = { otp: captcha, createdAt: Date.now() };
        }
        return res.json({
            success: true,
            message: 'Captcha generated (Fallback active)',
            data: captcha
        });
    }
});

// VERIFY OTP
router.post('/verify-otp', async (req, res) => {
    try {
        const { phone, otp } = req.body;
        if (!phone || !otp) {
            return res.status(400).json({ success: false, message: 'Phone and OTP are required' });
        }

        const formattedPhone = normalizePhone(phone);
        const rawPhone = phone.trim();

        let isValid = false;

        // Check memory store first
        if (global.otpMemoryStore[formattedPhone] && global.otpMemoryStore[formattedPhone].otp === otp.trim()) {
            isValid = true;
            delete global.otpMemoryStore[formattedPhone];
            delete global.otpMemoryStore[rawPhone];
        } else if (global.otpMemoryStore[rawPhone] && global.otpMemoryStore[rawPhone].otp === otp.trim()) {
            isValid = true;
            delete global.otpMemoryStore[formattedPhone];
            delete global.otpMemoryStore[rawPhone];
        } else {
            // Check MongoDB DB
            try {
                const otpRecord = await OTP.findOne({
                    $or: [{ phone: formattedPhone }, { phone: rawPhone }, { phone }]
                }).maxTimeMS(3000);

                if (otpRecord && otpRecord.otp === otp.trim()) {
                    isValid = true;
                    await OTP.deleteMany({
                        $or: [{ phone: formattedPhone }, { phone: rawPhone }, { phone }]
                    });
                }
            } catch (dbErr) {
                console.warn("OTP DB findOne warning:", dbErr.message);
            }
        }

        if (!isValid) {
            return res.status(400).json({ success: false, message: 'Invalid or expired OTP' });
        }

        res.json({ success: true, message: 'OTP verified successfully', data: { status: 'verified' } });
    } catch (e) {
        console.error("Verify OTP Error:", e);
        res.status(500).json({ success: false, message: 'OTP verification failed' });
    }
});

// REGISTER
router.post('/register', async (req, res) => {
    try {
        const { uid, name, email, phone, gender, dob, age, password, role } = req.body;

        global.memoryDB = global.memoryDB || { users: [], trains: [], bookings: [], lostItems: [] };
        let user = global.memoryDB.users.find(u => u.email === email || (uid && u.uid === uid));

        if (!user && mongoose.connection.readyState === 1) {
            try {
                user = await User.findOne({ $or: [{ uid }, { email }] }).maxTimeMS(1500);
            } catch (e) {}
        }

        if (user) {
            return res.status(400).json({ success: false, message: 'User already exists' });
        }

        const hashedPassword = password ? await bcrypt.hash(password, 10) : undefined;

        const newUser = {
            uid: uid || 'user_' + Date.now(),
            name,
            email,
            phone: normalizePhone(phone) || phone,
            gender: gender || 'other',
            age: parseInt(age) || 0,
            password: hashedPassword,
            role: role || 'user',
            isActive: true
        };
        global.memoryDB.users.push(newUser);

        if (mongoose.connection.readyState === 1) {
            try {
                const userDoc = new User(newUser);
                await userDoc.save();
            } catch (e) {}
        }

        const responseData = { ...newUser };
        delete responseData.password;
        res.status(201).json({ success: true, data: responseData });
    } catch (e) {
        console.error("Register Error:", e);
        res.status(500).json({ success: false, message: e.message });
    }
});

// LOGIN
router.post('/login', async (req, res) => {
    try {
        const { email, password, firebaseToken, role } = req.body;

        global.memoryDB = global.memoryDB || { users: [], trains: [], bookings: [], lostItems: [] };

        // ADMIN LOGIN (Direct & Database Admin Support with instant fallback)
        if ((email === 'bodigeashritha22@gmail.com' || email === 'ashrithan7@gmail.com') && (password === 'Ashritha@2007' || password === 'admin123')) {
            let adminUser = {
                uid: 'admin_123',
                name: 'System Admin',
                email: email,
                role: 'admin',
                isActive: true
            };

            const token = jwt.sign({ uid: adminUser.uid, role: 'admin', name: adminUser.name }, process.env.JWT_SECRET);
            return res.json({
                success: true,
                data: {
                    token,
                    user: { uid: adminUser.uid, name: adminUser.name, email: adminUser.email, role: 'admin' }
                }
            });
        }

        // Check memory DB first for fast instant login
        let user = global.memoryDB.users.find(u => u.email === email || (firebaseToken && u.uid === firebaseToken));

        if (!user && mongoose.connection.readyState === 1) {
            try {
                user = await User.findOne({ $or: [{ email }, { uid: firebaseToken }] }).maxTimeMS(1500);
            } catch (e) {}
        }

        if (!user) {
            // Auto create user if not found
            user = {
                uid: firebaseToken || 'user_' + Date.now(),
                name: 'Nexus User',
                email: email || 'user@nexusrail.com',
                role: role || 'user',
                phone: '',
                gender: 'other',
                age: 25,
                photoUrl: ''
            };
            global.memoryDB.users.push(user);
        }

        // Check password if stored in memory/DB and password was provided
        if (password && user.password && !user.password.startsWith('$2') && user.password !== password) {
            return res.status(401).json({ success: false, message: 'Invalid email or password' });
        }

        const token = jwt.sign({ uid: user.uid, role: user.role, name: user.name }, process.env.JWT_SECRET);
        return res.json({
            success: true,
            data: {
                token,
                user: {
                    uid: user.uid,
                    name: user.name,
                    email: user.email,
                    role: user.role,
                    phone: user.phone || '',
                    gender: user.gender || 'other',
                    age: user.age || 0,
                    photoUrl: user.photoUrl || ''
                }
            }
        });
    } catch (e) {
        console.error("Login Error:", e);
        res.status(500).json({ success: false, message: e.message });
    }
});

module.exports = router;
