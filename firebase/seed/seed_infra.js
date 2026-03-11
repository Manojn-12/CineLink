const { db, admin } = require('./config');

const CITIES = ["Bengaluru", "Mumbai", "Delhi", "Chennai", "Hyderabad"];
const CHAINS = ["PVR", "INOX", "Cinepolis", "Miraj", "Carnival"];

const MOVIES = [
    { movieId: "m1", title: "Deva", genres: ["Action", "Thriller"], certification: "UA", languages: ["Hindi", "Telugu"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/2/29/Deva_2025_film_poster.jpg" },
    { movieId: "m2", title: "War 2", genres: ["Spy", "Action"], certification: "UA", languages: ["Hindi", "Tamil"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/c/c3/Pathaan_film_poster.jpg" },
    { movieId: "m3", title: "Pushpa 2", genres: ["Action", "Drama"], certification: "UA", languages: ["Telugu", "Hindi"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/c/cb/Jailer_2023_Tamil_film_poster.jpg" },
    { movieId: "m4", title: "Avatar 3", genres: ["Sci-Fi"], certification: "UA", languages: ["English", "Hindi"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/5/54/Avatar_The_Way_of_Water_poster.jpg" },
    { movieId: "m5", title: "Raja Saab", genres: ["Horror"], certification: "UA", languages: ["Telugu"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/8/84/Kantara_poster.jpeg" },
    { movieId: "m6", title: "Singham Again", genres: ["Action"], certification: "UA", languages: ["Hindi"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/3/3d/Jawan_film_poster.jpg" },
    { movieId: "m7", title: "Kanguva", genres: ["Fantasy"], certification: "UA", languages: ["Tamil"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/c/cb/Jailer_2023_Tamil_film_poster.jpg" },
    { movieId: "m8", title: "Game Changer", genres: ["Political"], certification: "UA", languages: ["Telugu"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/d/d7/RRR_Poster.jpg" },
    { movieId: "m9", title: "Sky Force", genres: ["War"], certification: "UA", languages: ["Hindi"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/3/3d/Jawan_film_poster.jpg" },
    { movieId: "m10", title: "Toxic", genres: ["Crime"], certification: "A", languages: ["Kannada"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/2/24/Leo_film_poster.jpg" },
    { movieId: "m11", title: "Fateh", genres: ["Action"], certification: "UA", languages: ["Hindi"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/8/84/Kantara_poster.jpeg" },
    { movieId: "m12", title: "Ramayana", genres: ["Epic"], certification: "UA", languages: ["Hindi"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/d/d7/RRR_Poster.jpg" },
    { movieId: "m13", title: "Spirit", genres: ["Action"], certification: "A", languages: ["Telugu"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/9/93/Vikram_2022_poster.jpg" },
    { movieId: "m14", title: "Coolie", genres: ["Action"], certification: "UA", languages: ["Tamil"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/c/cb/Jailer_2023_Tamil_film_poster.jpg" },
    { movieId: "m15", title: "Joker 2", genres: ["Drama"], certification: "A", languages: ["English"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/4/4a/Oppenheimer_%28film%29.jpg" },
    { movieId: "m16", title: "Animal Park", genres: ["Action"], certification: "A", languages: ["Hindi"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/9/90/Animal_%282023_film%29_poster.jpg" },
    { movieId: "m17", title: "KGF 3", genres: ["Action"], certification: "UA", languages: ["Kannada"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/d/d0/K.G.F_Chapter_2.jpg" },
    { movieId: "m18", title: "Kantara 2", genres: ["Folklore"], certification: "UA", languages: ["Kannada"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/8/84/Kantara_poster.jpeg" },
    { movieId: "m19", title: "Vishwambhara", genres: ["Fantasy"], certification: "UA", languages: ["Telugu"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/d/d7/RRR_Poster.jpg" },
    { movieId: "m20", title: "Mufasa", genres: ["Animation"], certification: "U", languages: ["English", "Hindi"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/4/4a/Oppenheimer_%28film%29.jpg" }
];

async function seedInfra() {
    console.log("Seeding Global Settings and Theatres...");

    let initialBatch = db.batch();
    initialBatch.set(db.collection('admin_settings').doc('global'), {
        settingId: "global",
        serviceFeePercent: 10.0,
        referralPoolPercent: 50.0,
        referralDistribution: [25.0, 20.0, 15.0, 12.0, 10.0, 8.0, 5.0, 2.0, 2.0, 1.0],
        updatedAt: admin.firestore.Timestamp.now()
    });
    await initialBatch.commit();

    for (const city of CITIES) {
        let cityBatch = db.batch();

        for (let i = 0; i < 5; i++) {
            const theatreId = `theatre-${city.toLowerCase()}-${i}`;
            const ownerUid = `owner-${city.toLowerCase()}-${i}`;

            cityBatch.set(db.collection('theatres').doc(theatreId), {
                theatreId,
                name: `${CHAINS[i]} ${city}`,
                ownerUid,
                city,
                address: { street: "Main Road", city, state: "India" },
                approved: true,
                isActive: true,
                createdAt: admin.firestore.Timestamp.now()
            });

            for (const movie of MOVIES) {
                const showId = `show-${movie.movieId}-${theatreId}`;
                cityBatch.set(db.collection('shows').doc(showId), {
                    showId, movieId: movie.movieId, movieTitle: movie.title, theatreId,
                    theatreName: `${CHAINS[i]} ${city}`, language: movie.languages[0],
                    datetime: admin.firestore.Timestamp.now(),
                    basePrice: 200.0, availableSeats: 80, isActive: true,
                    seatLayout: { rows: 10, columns: 8 },
                    bookedSeats: []
                });
                cityBatch.set(db.collection('movies').doc(movie.movieId), { ...movie, isActive: true });
            }
        }
        await cityBatch.commit();
        console.log(`Completed seeding for ${city}`);
    }
    console.log("Infrastructure seeding successfully finished.");
    process.exit(0);
}
seedInfra();