const mongoose = require("mongoose");

const trainSchema = new mongoose.Schema({
  name: {
    type: String,
    required: true,
  },
  number: {
    type: String,
    required: true,
    unique: true,
  },
  from: {
    type: String,
    required: true,
  },
  to: {
    type: String,
    required: true,
  },
  departureTime: String,
  arrivalTime: String,
  seatsAvailable: {
    type: Number,
    default: 100,
  }
}, { timestamps: true });

module.exports = mongoose.model("Train", trainSchema);