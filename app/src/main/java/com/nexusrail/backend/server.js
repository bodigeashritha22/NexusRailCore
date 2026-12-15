require('dotenv').config();
const express = require('express');
const cors = require('cors');
const app = express();

app.use(cors());
app.use(express.json());

const { connectMySQL } = require('./config/mysql');
const { connectMongo } = require('./config/mongodb');

// Routes
const authRoutes = require('./routes/auth');
const trainRoutes = require('./routes/trains');
const seatRoutes = require('./routes/seats');
const paymentRoutes = require('./routes/payment');
const bookingRoutes = require('./routes/bookings');
const lostFoundRoutes = require('./routes/lostandfound');
const complaintRoutes = require('./routes/complaints');
const adminRoutes     = require('./routes/admin');
const userRoutes      = require('./routes/user');

app.use('/api/auth', authRoutes);
app.use('/api/user', userRoutes);
app.use('/api/trains', trainRoutes);
app.use('/api/seats', seatRoutes);
app.use('/api/payment', paymentRoutes);
app.use('/api/bookings', bookingRoutes);
app.use('/api/lostandfound', lostFoundRoutes);
app.use('/api/complaints', complaintRoutes);
app.use('/api/admin', adminRoutes);

// Health Check
app.get('/api/health', (req, res) => {
    res.json({ status: "ok", message: "Server is running" });
});

// Mock Lost & Found Chat Logic
app.post('/api/lostandfound/connect', (req, res) => {
    const { itemId } = req.body;
    res.json({
        success: true,
        data: {
            chatId: "CHAT_" + itemId,
            message: "Connection allowed. You can now chat with the reporter."
        }
    });
});

const PORT = process.env.PORT || 5000;
app.listen(PORT, async () => {
    console.log(`✅ NexusRail Backend running on port ${PORT}`);
    try {
        await connectMySQL();
        console.log(`✅ MySQL connected and tables ready`);
    } catch (err) {
        console.error(`❌ MySQL connection failed:`, err.message);
    }

    try {
        await connectMongo();
    } catch (err) {
        console.error(`❌ MongoDB connection failed:`, err.message);
    }
});
