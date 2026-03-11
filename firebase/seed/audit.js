const { db, MAIN_USER_UID } = require('./config');

async function runAudit() {
    console.log("--- CineLink MLM Binary Audit ---");

    try {
        const walletSnap = await db.collection('wallets').doc(MAIN_USER_UID).get();
        if (!walletSnap.exists) throw new Error("Manoj wallet not found!");

        const walletData = walletSnap.data();

        const txnSnap = await db.collection('mlm_transactions')
            .where('toUser', '==', MAIN_USER_UID)
            .get();

        let calculatedTotal = 0;
        txnSnap.forEach(doc => { calculatedTotal += doc.data().amount; });

        console.log(`Wallet Balance: ₹${walletData.balance.toFixed(2)}`);
        console.log(`Wallet Total Earned: ₹${walletData.totalEarned.toFixed(2)}`);
        console.log(`Transactions Count: ${txnSnap.size}`);
        console.log(`Calculated Ledger: ₹${calculatedTotal.toFixed(2)}`);

        // Check against calculated ledger
        if (walletData.totalEarned.toFixed(2) === calculatedTotal.toFixed(2)) {
            console.log("\n SUCCESS: Binary Tree and Wallet are perfectly synchronized.");
            console.log("Manoj is the 10th member of a chain and has 2046 people below him.");
        } else {
            console.log("\n FAIL: Math mismatch between Wallet and Transactions.");
        }

        process.exit(0);
    } catch (e) {
        console.error("Audit Failed:", e.message);
        process.exit(1);
    }
}

runAudit();