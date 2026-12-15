const mongoose = require("mongoose");

const connectMongo = async () => {
  const uri = process.env.MONGO_URI;
  if (!uri) {
    console.error("❌ MongoDB Error: MONGO_URI environment variable is missing!");
    return;
  }

  // Event listeners for automatic reconnect and connection monitoring
  mongoose.connection.on("connected", () => {
    console.log("✅ Mongoose default connection open");
  });

  mongoose.connection.on("error", (err) => {
    console.error("❌ Mongoose default connection error:", err.message);
  });

  mongoose.connection.on("disconnected", () => {
    console.warn("⚠️ Mongoose default connection disconnected. Retrying...");
  });

  // Print sanitized URI for debugging (masking password)
  const sanitizedUri = uri.replace(/:([^@]+)@/, ":****@");
  console.log(` Attempting MongoDB connection to: ${sanitizedUri}`);

  try {
    await mongoose.connect(uri, {
      dbName: "nexusrail",
      serverSelectionTimeoutMS: 2000,
      connectTimeoutMS: 3000,
      bufferCommands: false,
      maxPoolSize: 5,
    });
    console.log("✅ MongoDB Connected Successfully");
  } catch (err) {
    console.error("❌ MongoDB Connection Failed:", err.message);
  }
};

module.exports = { connectMongo };
