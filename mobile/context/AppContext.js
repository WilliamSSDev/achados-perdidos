import { createContext, useContext, useEffect, useState } from 'react';
import { ActivityIndicator, View } from 'react-native';
import { getAccount } from '../services/profileService';
import { onSessionExpired } from '../services/api';
import { readSession, saveSession } from '../services/sessionStorage';
const AppContext = createContext(null);
export function AppProvider({ children }) {
  const [session, changeSession] = useState(null);
  const [ready, setReady] = useState(false);
  const [localId, setLocalId] = useState(null);
  const [selectedItem, setSelectedItem] = useState(null);
  const [selectedProfile, setSelectedProfile] = useState(null);
  const [revision, setRevision] = useState(0);
  const refresh = () => setRevision((n) => n + 1);
  function setSession(value) { changeSession(value); saveSession(value); }
  function logout() { setSession(null); setLocalId(null); setSelectedItem(null); setSelectedProfile(null); refresh(); }
  useEffect(() => {
    onSessionExpired(() => { changeSession(null); saveSession(null); });
    let active = true;
    (async () => {
      const stored = await readSession();
      if (stored?.token) {
        try { const account = await getAccount(stored.token); if (active) changeSession({ ...stored, ...account, userId: account.id }); }
        catch { await saveSession(null); }
      }
      if (active) setReady(true);
    })();
    return () => { active = false; onSessionExpired(() => {}); };
  }, []);
  const profile = session ? { id: session.userId, name: session.name || 'Meu perfil', email: session.email, city: session.city, avatarUrl: session.avatarUrl } : null;
  if (!ready) return <View style={{ flex: 1, justifyContent: 'center' }}><ActivityIndicator color="#2868F0" /></View>;
  return <AppContext.Provider value={{ session, setSession, localId, setLocalId, selectedItem, setSelectedItem, selectedProfile, setSelectedProfile, profile, logout, revision, refresh }}>{children}</AppContext.Provider>;
}
export const useApp = () => useContext(AppContext);
