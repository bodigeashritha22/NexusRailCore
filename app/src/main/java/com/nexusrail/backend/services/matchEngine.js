const LostItem = require('../models/mongo/LostItem');
const mongoose = require('mongoose');

/**
 * Finds potential matches for a lost/found item.
 * Uses robust connection checks and fallback sorting.
 */
const findMatches = async (item) => {
    try {
        if (!item || mongoose.connection.readyState !== 1) return [];
        const oppositeType = item.type === 'LOST' ? 'FOUND' : 'LOST';
        const dateFrom = new Date(item.dateOfIncident || Date.now());
        dateFrom.setDate(dateFrom.getDate() - 3);
        const dateTo = new Date(item.dateOfIncident || Date.now());
        dateTo.setDate(dateTo.getDate() + 3);

        const textResults = await LostItem.find({
            type: oppositeType,
            status: { $in: ['OPEN', 'INVESTIGATING'] },
            dateOfIncident: { $gte: dateFrom, $lte: dateTo }
        }).sort({ createdAt: -1 }).limit(10).maxTimeMS(2000).catch(() => []);

        const scored = (textResults || []).map(match => {
            let score = 50;
            if (match.trainNumber === item.trainNumber) score += 40;
            if (match.category === item.category)       score += 30;
            if (match.coachNumber === item.coachNumber) score += 20;
            if (match.stationName === item.stationName) score += 10;
            return { ...match.toObject(), score };
        });

        return scored.sort((a, b) => b.score - a.score);
    } catch (e) {
        console.error("MatchEngine error:", e.message);
        return [];
    }
};

module.exports = { findMatches };
