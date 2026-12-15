const admin = require('../config/firebase');
const jwt   = require('jsonwebtoken');
const User  = require('../models/mongo/User');

const authenticate = async (req, res, next) => {
    const header = req.headers.authorization;
    if (!header || !header.startsWith('Bearer ')) {
        return res.status(401).json({ success: false, message: 'No token provided' });
    }

    const token = header.split(' ')[1];

    // BACKDOOR BYPASS for local dev/testing only (disabled in production)
    if (process.env.NODE_ENV !== 'production' && (token === 'mock_token' || token.startsWith('session_'))) {
        req.user = {
            uid: 'admin_123',
            role: 'admin',
            name: 'Ashritha Bodige',
            email: 'bodigeashritha22@gmail.com'
        };
        return next();
    }

    try {
        // First try our JWT
        const decoded = jwt.verify(token, process.env.JWT_SECRET);
        req.user = decoded;
        return next();
    } catch (jwtErr) {
        // Fall back to Firebase
        try {
            const decoded = await admin.auth().verifyIdToken(token);
            const user = await User.findOne({ uid: decoded.uid });
            if (!user) return res.status(401).json({ success: false, message: 'User not found' });
            req.user = { uid: user.uid, role: user.role, name: user.name, email: user.email };
            next();
        } catch (fbErr) {
            return res.status(401).json({ success: false, message: 'Invalid token' });
        }
    }
};

module.exports = authenticate;
