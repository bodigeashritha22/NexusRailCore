const mysql = require('mysql2/promise');

let pool = null;

// ========================================
// CONNECT TO TiDB CLOUD MYSQL
// ========================================

const connectMySQL = async () => {
    const connectionUri =
        process.env.MYSQL_URL ||
        process.env.MYSQL_PUBLIC_URL ||
        process.env.MYSQL_URI;

    if (!connectionUri) {
        throw new Error(
            'MYSQL_URL is missing in environment variables'
        );
    }

    let dbUrl;

    try {
        dbUrl = new URL(connectionUri);
    } catch (error) {
        throw new Error('Invalid MySQL connection URL');
    }

    const config = {
        host: dbUrl.hostname,
        port: Number(dbUrl.port || 4000),
        user: decodeURIComponent(dbUrl.username),
        password: decodeURIComponent(dbUrl.password),
        database: decodeURIComponent(
            dbUrl.pathname.replace(/^\//, '')
        ) || 'test',

        // TiDB Cloud requires secure TLS
        ssl: {
            rejectUnauthorized: true,
            minVersion: 'TLSv1.2'
        },

        waitForConnections: true,
        connectionLimit: 10,
        queueLimit: 0,
        connectTimeout: 20000,
        enableKeepAlive: true,
        keepAliveInitialDelay: 10000
    };

    if (!config.host || !config.user || !config.password) {
        throw new Error('Incomplete TiDB connection details');
    }

    pool = mysql.createPool(config);

    try {
        const connection = await pool.getConnection();

        await connection.query('SELECT 1');

        console.log('✅ TiDB MySQL Connected Successfully');

        connection.release();

        await createTables();

        console.log('✅ All MySQL tables are ready');

    } catch (error) {
        console.error(
            '❌ TiDB Connection Error:',
            error.code,
            error.message
        );

        if (pool) {
            await pool.end().catch(() => {});
            pool = null;
        }

        throw error;
    }
};


// ========================================
// CREATE DATABASE TABLES
// ========================================

const createTables = async () => {

    await pool.execute(`
        CREATE TABLE IF NOT EXISTS trains (
            id VARCHAR(20) PRIMARY KEY,
            name VARCHAR(100) NOT NULL,
            from_station VARCHAR(10) NOT NULL,
            to_station VARCHAR(10) NOT NULL,
            departure TIME NOT NULL,
            arrival TIME NOT NULL,
            duration VARCHAR(20),
            days_run VARCHAR(20),
            train_type VARCHAR(20),
            status ENUM('ACTIVE','CANCELLED','DELAYED')
                DEFAULT 'ACTIVE',
            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        )
    `);

    await pool.execute(`
        CREATE TABLE IF NOT EXISTS seats (
            id VARCHAR(40) PRIMARY KEY,
            train_id VARCHAR(20),
            coach_number VARCHAR(10),
            coach_class ENUM('SL','3AC','2AC','1AC','CC')
                NOT NULL,
            seat_number VARCHAR(10) NOT NULL,
            seat_row INT,
            seat_col INT,
            seat_type ENUM(
                'GENERAL',
                'WOMEN_RESERVED',
                'WOMEN_PREFERRED',
                'DISABLED'
            ) DEFAULT 'GENERAL',
            FOREIGN KEY (train_id) REFERENCES trains(id)
        )
    `);

    await pool.execute(`
        CREATE TABLE IF NOT EXISTS bookings (
            id VARCHAR(40) PRIMARY KEY,
            user_id VARCHAR(40) NOT NULL,
            train_id VARCHAR(20) NOT NULL,
            seat_id VARCHAR(40) NOT NULL,
            journey_date DATE NOT NULL,
            pnr_number VARCHAR(15) UNIQUE NOT NULL,
            coach_class VARCHAR(5),
            from_station VARCHAR(10),
            to_station VARCHAR(10),
            fare DECIMAL(8,2),
            passenger_name VARCHAR(100),
            passenger_age INT,
            passenger_gender VARCHAR(20),
            payment_status ENUM(
                'PENDING','PAID','REFUNDED'
            ) DEFAULT 'PENDING',
            booking_status ENUM(
                'CONFIRMED',
                'CANCELLED',
                'WAITLISTED',
                'COMPLETED'
            ) DEFAULT 'CONFIRMED',
            razorpay_order_id VARCHAR(60),
            razorpay_payment_id VARCHAR(60),
            booked_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
            FOREIGN KEY (train_id) REFERENCES trains(id),
            FOREIGN KEY (seat_id) REFERENCES seats(id)
        )
    `);

    await pool.execute(`
        CREATE TABLE IF NOT EXISTS seat_availability (
            id VARCHAR(40) PRIMARY KEY,
            seat_id VARCHAR(40),
            journey_date DATE,
            is_occupied TINYINT(1) DEFAULT 0,
            is_locked TINYINT(1) DEFAULT 0,
            lock_expires TIMESTAMP NULL,
            locked_by VARCHAR(40),
            booking_id VARCHAR(40),
            UNIQUE KEY unique_seat_date (seat_id, journey_date),
            FOREIGN KEY (seat_id) REFERENCES seats(id)
        )
    `);

    console.log('✅ Base tables created');

    await runMigrations();

    await seedData();
};


// ========================================
// DATABASE MIGRATIONS
// ========================================

const runMigrations = async () => {

    try {
        const [columns] = await pool.execute(
            "SHOW COLUMNS FROM bookings LIKE 'passenger_age'"
        );

        if (columns.length === 0) {
            await pool.execute(`
                ALTER TABLE bookings
                ADD COLUMN passenger_age INT AFTER passenger_name
            `);
        }

        await pool.execute(`
            ALTER TABLE bookings
            MODIFY COLUMN passenger_gender VARCHAR(20)
        `);

        await pool.execute(`
            ALTER TABLE bookings
            MODIFY COLUMN booking_status
            ENUM('CONFIRMED','CANCELLED','WAITLISTED','COMPLETED')
            DEFAULT 'CONFIRMED'
        `);

        console.log('✅ Database migrations completed');

    } catch (error) {
        console.error(
            '❌ Migration Error:',
            error.message
        );

        throw error;
    }
};


// ========================================
// SEED INITIAL TRAIN DATA
// ========================================

const seedData = async () => {

    const [trains] = await pool.execute(
        'SELECT COUNT(*) AS count FROM trains'
    );

    if (Number(trains[0].count) === 0) {

        console.log('Seeding initial train data...');

        await pool.execute(`
            INSERT INTO trains
            (
                id, name, from_station, to_station,
                departure, arrival, duration,
                days_run, train_type
            )
            VALUES
            (
                '12001', 'Shatabdi Express', 'NDLS', 'BCT',
                '06:00:00', '23:45:00',
                '17h 45m', 'Daily', 'SHATABDI'
            ),
            (
                '12951', 'Rajdhani Express', 'BCT', 'NDLS',
                '16:30:00', '08:30:00',
                '16h 00m', 'Daily', 'RAJDHANI'
            ),
            (
                '12267', 'Duronto Express', 'HWH', 'NDLS',
                '20:00:00', '10:30:00',
                '14h 30m', 'Tue, Fri', 'DURONTO'
            )
        `);

        const trainIds = ['12001', '12951', '12267'];
        const classes = ['CC', 'SL', '3AC'];

        for (const trainId of trainIds) {

            for (const coachClass of classes) {

                for (let i = 1; i <= 5; i++) {

                    const seatId =
                        `${trainId}_${coachClass}_${i}`;

                    await pool.execute(`
                        INSERT INTO seats
                        (
                            id, train_id, coach_number,
                            coach_class, seat_number,
                            seat_row, seat_col
                        )
                        VALUES (?, ?, ?, ?, ?, ?, ?)
                    `, [
                        seatId,
                        trainId,
                        'A1',
                        coachClass,
                        String(i),
                        Math.ceil(i / 2),
                        i % 2 === 0 ? 2 : 1
                    ]);
                }
            }
        }

        console.log('✅ Initial trains and seats seeded');
    } else {
        console.log('ℹ️ Existing train data found; skipping seed');
    }
};


// ========================================
// GET MYSQL CONNECTION POOL
// ========================================

const getPool = () => {

    if (!pool) {
        throw new Error(
            'MySQL is not connected. Call connectMySQL() first.'
        );
    }

    return pool;
};


// ========================================
// EXPORTS
// ========================================

module.exports = {
    connectMySQL,
    getPool
};
