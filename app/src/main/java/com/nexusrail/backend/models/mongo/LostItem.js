const mongoose = require('mongoose');

const lostItemSchema = new mongoose.Schema({
    type:           { type: String, enum: ['LOST','FOUND'], required: true },
    reporterId:     { type: String, required: true },
    reporterName:   { type: String },
    reporterPhone:  { type: String },
    reporterEmail:  { type: String },

    itemName:       { type: String, required: true },
    category:       { type: String, enum: [
        'WALLET','PHONE','LAPTOP','BAG','JEWELLERY',
        'DOCUMENTS','CLOTHING','KEYS','OTHER'
    ]},
    description:    { type: String, required: true },
    photoUrls:      [{ type: String }],

    trainNumber:    { type: String },
    coachNumber:    { type: String },
    seatNumber:     { type: String },
    stationName:    { type: String },
    dateOfIncident: { type: Date },

    status:         { type: String,
        enum: ['OPEN','INVESTIGATING','MATCHED','CLOSED','RETURNED'],
        default: 'OPEN' },
    assignedStaffId: { type: String },
    assignedAt:     { type: Date },

    matchedItemId:  { type: mongoose.Schema.Types.ObjectId },
    matchScore:     { type: Number },

    staffNotes:     [{
        staffId:   String,
        note:      String,
        timestamp: { type: Date, default: Date.now }
    }],

    contactHistory: [{
        method:    String,  // 'CALL','EMAIL','APP'
        result:    String,
        timestamp: { type: Date, default: Date.now }
    }],

    deviceInfo: {
        model:     String,
        osVersion: String,
        deviceId:  String,
        reportedFrom: String // e.g., "Android App v1.0"
    }

}, { timestamps: true });

// Text index for full-text search matching
lostItemSchema.index({
    itemName: 'text',
    description: 'text',
    category: 'text'
});

module.exports = mongoose.model('LostItem', lostItemSchema);