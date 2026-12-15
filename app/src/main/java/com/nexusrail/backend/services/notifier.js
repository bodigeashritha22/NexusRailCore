const twilio = require('twilio');

let client = null;
const accountSid = (process.env.TWILIO_ACCOUNT_SID && process.env.TWILIO_ACCOUNT_SID.startsWith('AC'))
    ? process.env.TWILIO_ACCOUNT_SID
    : (process.env.TWILIO_SID && process.env.TWILIO_SID.startsWith('AC') ? process.env.TWILIO_SID : null);

if (accountSid && process.env.TWILIO_TOKEN) {
    try {
        client = twilio(accountSid, process.env.TWILIO_TOKEN);
        console.log("✅ Twilio Client Initialized");
    } catch (e) {
        console.warn("Twilio init warning:", e.message);
    }
} else {
    console.log("ℹ️ Twilio SMS disabled (Dev SMS mode active)");
}

const sendPushToUser = async (userId, title, message) => {
    console.log(`Push → ${userId}: ${title} - ${message}`);
};

const sendSMS = async (phone, message) => {
    try {
        if (client && process.env.TWILIO_PHONE) {
            const response = await client.messages.create({
                body: message,
                from: process.env.TWILIO_PHONE,
                to: phone
            });
            console.log(`SMS sent to ${phone}: ${response.sid}`);
            return response;
        } else {
            console.log(`[Dev SMS] To ${phone}: ${message}`);
            return { sid: "DEV_MOCK_SID" };
        }
    } catch (error) {
        console.error(`Failed to send SMS to ${phone}:`, error);
        throw error;
    }
};

const sendEmail = async (email, subject, message) => {
    console.log(`Email → ${email}: ${subject}`);
};

module.exports = {
    sendPushToUser,
    sendSMS,
    sendEmail
};
