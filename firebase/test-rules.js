const { initializeTestEnvironment, assertSucceeds, assertFails } = require('@firebase/rules-unit-testing');
const fs = require('fs');

let testEnv;

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: 'cinelink-test',
    firestore: {
      rules: fs.readFileSync('./firestore.rules', 'utf8'),
      host: '127.0.0.1',
      port: 8086 // <-- updated port
    }
  });
});

after(async () => {
  await testEnv.cleanup();
});

describe('Firestore Security Rules', () => {
  it('should allow authenticated user to read own profile', async () => {
    const alice = testEnv.authenticatedContext('alice');
    const doc = alice.firestore().collection('users').doc('alice');
    await assertSucceeds(doc.get());
  });

  it('should deny unauthenticated read of user profile', async () => {
    const unauth = testEnv.unauthenticatedContext();
    const doc = unauth.firestore().collection('users').doc('alice');
    await assertFails(doc.get());
  });

  it('should allow user to create own profile', async () => {
    const bob = testEnv.authenticatedContext('bob');
    const doc = bob.firestore().collection('users').doc('bob');
    await assertSucceeds(doc.set({
      uid: 'bob',
      name: 'Bob Smith',
      phone: '+919876543210',
      role: 'user',
      walletBalance: 0,
      isActive: true
    }));
  });

  it('should deny user from setting admin role on signup', async () => {
    const charlie = testEnv.authenticatedContext('charlie');
    const doc = charlie.firestore().collection('users').doc('charlie');
    await assertFails(doc.set({
      uid: 'charlie',
      name: 'Charlie Hacker',
      phone: '+919876543210',
      role: 'admin', // Attempting to set admin role
      walletBalance: 0,
      isActive: true
    }));
  });

  it('should deny client-side wallet balance update', async () => {
    const dave = testEnv.authenticatedContext('dave');
    await dave.firestore().collection('users').doc('dave').set({
      uid: 'dave',
      name: 'Dave',
      phone: '+919876543210',
      role: 'user',
      walletBalance: 0
    });
    await assertFails(dave.firestore().collection('users').doc('dave').update({
      walletBalance: 1000000
    }));
  });
});
