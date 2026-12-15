const mongoose = require("mongoose");

const connectMongo = async () => {
  const uri = process.env.MONGO_URI;
  if (!uri) {
    console.error("❌ MongoDB Error: MONGO_URI environment variable is missing!");
    return;
  }

  // Print sanitized URI for debugging (masking password)
  const sanitizedUri = uri.replace(/:([^@]+)@/, ":****@");
  console.log(` Attempting MongoDB connection to: ${sanitizedUri}`);

  try {
    await mongoose.connect(uri, {
      serverSelectionTimeoutMS: 5000,
      connectTimeoutMS: 10000,
    });
    console.log("✅ MongoDB Connected Successfully");
  } catch (err) {
    console.error("❌ MongoDB Connection Failed:", err.message);
  }
};

module.exports = { connectMongo };
