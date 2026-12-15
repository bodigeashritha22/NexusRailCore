const LostItem = require('../models/mongo/LostItem');

/**
 * Finds potential matches for a lost/found item.
 * Uses:
 *   1. Exact train + category match (highest confidence)
 *   2. MongoDB full-text search on description
 *   3. Proximity of date (±3 days)
 * Returns scored array sorted by confidence desc.
 */
const findMatches = async (item) => {
    const oppositeType = item.type === 'LOST' ? 'FOUND' : 'LOST';
    const dateFrom = new Date(item.dateOfIncident);
    dateFrom.setDate(dateFrom.getDate() - 3);
    const dateTo = new Date(item.dateOfIncident);
    dateTo.setDate(dateTo.getDate() + 3);

    // Full-text search
    const textResults = await LostItem.find({
        type: oppositeType,
        status: { $in: ['OPEN', 'INVESTIGATING'] },
        $text: { $search: item.itemName + ' ' + item.description },
        dateOfIncident: { $gte: dateFrom, $lte: dateTo }
    }, { score: { $meta: 'textScore' } })
    .sort({ score: { $meta: 'textScore' } })
    .limit(10);

    // Score each match
    const scored = textResults.map(match => {
        let score = match._doc?.__score || 0;

        if (match.trainNumber === item.trainNumber) score += 40;
        if (match.category === item.category)       score += 30;
        if (match.coachNumber === item.coachNumber) score += 20;
        if (match.stationName === item.stationName) score += 10;

        return { ...match.toObject(), score };
    });

    return scored.filter(m => m.score > 30).sort((a, b) => b.score - a.score);
};

module.exports = { findMatches };