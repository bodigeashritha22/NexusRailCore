const fs = require('fs');
const path = require('path');

const DB_PATH = path.join(__dirname, '../memory_db.json');

const loadDB = () => {
    try {
        if (fs.existsSync(DB_PATH)) {
            const data = fs.readFileSync(DB_PATH, 'utf8');
            const parsed = JSON.parse(data);
            if (parsed && parsed.trains && parsed.trains.length > 0) {
                return parsed;
            }
        }
    } catch (e) {
        console.warn("Could not load memory_db.json, using defaults:", e.message);
    }

    const defaults = {
        users: [
            { uid: 'admin_123', name: 'System Admin', email: 'bodigeashritha22@gmail.com', password: 'Ashritha@2007', role: 'admin', isActive: true },
            { uid: 'admin_7', name: 'Admin', email: 'ashrithan7@gmail.com', password: 'admin123', role: 'admin', isActive: true }
        ],
        trains: [
            { id: '12951', name: 'Rajdhani Express', from_station: 'Delhi', to_station: 'Mumbai', departure: '16:30', arrival: '08:35', base_fare: 1500 },
            { id: '12004', name: 'Shatabdi Express', from_station: 'Bangalore', to_station: 'Chennai', departure: '06:00', arrival: '11:00', base_fare: 650 },
            { id: '12301', name: 'Howrah Rajdhani', from_station: 'Kolkata', to_station: 'Delhi', departure: '17:00', arrival: '10:00', base_fare: 1800 },
            { id: '12625', name: 'Kerala Express', from_station: 'Trivandrum', to_station: 'Delhi', departure: '11:15', arrival: '04:30', base_fare: 1400 }
        ],
        bookings: [],
        lostItems: []
    };
    saveDB(defaults);
    return defaults;
};

const saveDB = (db) => {
    try {
        fs.writeFileSync(DB_PATH, JSON.stringify(db, null, 2), 'utf8');
    } catch (e) {
        console.warn("Could not save memory_db.json:", e.message);
    }
};

global.memoryDB = loadDB();

module.exports = {
    getDB: () => global.memoryDB,
    saveDB: () => saveDB(global.memoryDB)
};
