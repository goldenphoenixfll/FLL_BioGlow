const db = new Promise((resolve, reject) => {
  const open = indexedDB.open('stinknet-trail-quest-web', 1);
  open.onupgradeneeded = () => {
    open.result.createObjectStore('sightings', { keyPath: 'id' });
    open.result.createObjectStore('cleanings', { keyPath: 'id' });
  };
  open.onsuccess = () => resolve(open.result);
  open.onerror = () => reject(open.error);
});

async function transaction(table, mode, operation) {
  const database = await db;
  return new Promise((resolve, reject) => {
    const tx = database.transaction(table, mode);
    const request = operation(tx.objectStore(table));
    tx.oncomplete = () => resolve(request.result);
    tx.onabort = () => reject(tx.error ?? new Error('Local storage transaction failed'));
  });
}

export const listSightings = async () =>
  (await transaction('sightings', 'readonly', (store) => store.getAll())).sort((a, b) => b.savedAt - a.savedAt);

export const saveSighting = (sighting) =>
  transaction('sightings', 'readwrite', (store) => store.put(sighting));

export const recordCleaning = (event) =>
  transaction('cleanings', 'readwrite', (store) => store.put(event));
