const admin = require('firebase-admin');
const serviceAccount = require('./serviceAccountKey.json');

admin.initializeApp({
  credential: admin.credential.cert(serviceAccount)
});

const db = admin.firestore();

async function initAdminSettings() {
  try {
    const settingsRef = db.collection('admin_settings').doc('global');
    
    await settingsRef.set({
      settingId: 'global',
      serviceFeePercent: 10.0,
      referralPoolPercent: 50.0,
      companySharePercent: 50.0,
      referralExpiryDays: 30,
      referralDistribution: [25.0, 20.0, 15.0, 12.0, 10.0, 8.0, 5.0, 2.0, 2.0, 1.0],
      minBookingAmount: 100.0,
      maxWalletBalance: 50000.0,
      fraudThresholds: {
        maxReferralsPerDay: 10,
        maxDevicesPerUser: 3
      },
      maintenanceMode: false,
      updatedBy: 'system',
      updatedAt: admin.firestore.FieldValue.serverTimestamp()
    });
    
    console.log('✅ Admin settings initialized successfully');
    process.exit(0);
  } catch (error) {
    console.error('❌ Error initializing admin settings:', error);
    process.exit(1);
  }
}

initAdminSettings();
