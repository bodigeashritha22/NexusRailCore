const mongoose = require('mongoose');

const userSchema = new mongoose.Schema({
    uid:          { type: String, required: true, unique: true },
    name:         { type: String, required: true },
    email:        { type: String, required: true, unique: true },
    password:     { type: String }, // For staff/manual accounts
    phone:        { type: String },
    gender:       { type: String, enum: ['male','female','other'], default: 'other' },
    role:         { type: String, enum: ['user','admin','staff'], default: 'user' },
    photoUrl:     { type: String, default: '' },
    age:          { type: Number, default: 0 },
    staffStation: { type: String },   // for staff accounts
    isActive:     { type: Boolean, default: true },
    isEmailVerified: { type: Boolean, default: false },
    fcmToken:     { type: String, default: '' },
    createdAt:    { type: Date, default: Date.now },
    lastLogin:    { type: Date }
}, { timestamps: true });

module.exports = mongoose.model('User', userSchema);