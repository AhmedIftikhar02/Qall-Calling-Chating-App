const functions = require("firebase-functions");
const admin = require("firebase-admin");

admin.initializeApp();

exports.sendChatNotification = functions.firestore
  .document("messages/{senderId}/{receiverId}/{messageId}")
  .onCreate(async (snap, context) => {
    const messageData = snap.data();

    const receiverId = messageData.receiverId;
    const senderName = messageData.senderName || "New Message";
    const messageText = messageData.message || "You have a new message";

    // Get receiver's FCM token
    try {
      const userDoc = await admin.firestore().collection("qall-users").doc(receiverId).get();
      const userData = userDoc.data();
      const fcmToken = userData?.fcmToken;

      if (!fcmToken) {
        console.log("FCM token not found for receiver:", receiverId);
        return null;
      }

      const payload = {
        notification: {
          title: senderName,
          body: messageText
        },
        data: {
          senderId: messageData.senderId,
          messageId: messageData.messageId
        }
      };

      await admin.messaging().sendToDevice(fcmToken, payload);
      console.log("Notification sent successfully to:", receiverId);
    } catch (error) {
      console.error("Error sending notification:", error);
    }

    return null;
  });
