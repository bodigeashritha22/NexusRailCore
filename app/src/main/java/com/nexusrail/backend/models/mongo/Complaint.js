const mongoose = require('mongoose');

const complaintSchema = new mongoose.Schema({
    reporterId: { type: String, required: true },
    reporterName: { type: String, required: true },
    reporterPhone: { type: String },
    trainNumber: { type: String, required: true },
    coachNumber: { type: String },
    seatNumber: { type: String },
    issueType: {
        type: String,
        enum: ['HARASSMENT', 'CLEANLINESS', 'TECHNICAL', 'MEDICAL', 'SECURITY', 'OTHER'],
        required: true
    },
    description: { type: String, required: true },
    status: {
        type: String,
        enum: ['OPEN', 'IN_PROGRESS', 'RESOLVED', 'CLOSED'],
        default: 'OPEN'
    },
    severity: {
        type: String,
        enum: ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'],
        default: 'MEDIUM'
    },
    assignedStaffId: { type: String },
    resolutionNote: { type: String },
    createdAt: { type: Date, default: Date.now },
    resolvedAt: { type: Date }
}, { timestamps: true });

module.exports = mongoose.model('Complaint', complaintSchema);