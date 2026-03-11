// check-doc.js
const { initializeApp } = require('firebase-admin/app');
const { getFirestore } = require('firebase-admin/firestore');

initializeApp({ projectId: 'cinelink-dev-2ef0d' });

const db = getFirestore();

(async () => {
  try {
    const doc = await db.collection('shows').doc('show-rrr-1').get();
    console.log('exists:', doc.exists);
    if (doc.exists) console.log(JSON.stringify(doc.data(), null, 2));
  } catch (e) {
    console.error('error:', e);
  }
})();
