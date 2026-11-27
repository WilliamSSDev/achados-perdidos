import { useEffect, useState } from 'react';
import { Redirect, router, useLocalSearchParams } from 'expo-router';
import ProfileScreen from '../../screens/ProfileScreen';
import { useApp } from '../../context/AppContext';
import { getProfile } from '../../services/profileService';
import { getInbox } from '../../services/messageService';
import LoadingPage from '../../components/LoadingPage';
export default function Profile() {
 const { userId } = useLocalSearchParams(); const { session, profile, logout, revision } = useApp();
 const [publicProfile, setPublicProfile] = useState(null), [error, setError] = useState(''), [unread, setUnread] = useState(0), [reload, setReload] = useState(0);
 const own = !userId || String(userId) === String(session?.userId);
 useEffect(() => {
  if (!session) return; let active = true;
  if (own) {
   const load = () => getInbox(session.token).then((threads) => { if (active) setUnread(threads.reduce((sum, t) => sum + t.unread, 0)); }).catch(() => {});
   load(); const timer = setInterval(load, 3000); return () => { active = false; clearInterval(timer); };
  }
  getProfile(session.token, userId).then((data) => { if (active) { setPublicProfile(data); setError(''); } }).catch((e) => { if (active) setError(e.message); });
  return () => { active = false; };
 }, [session, userId, own, revision, reload]);
 if (!session) return <Redirect href="/login" />;
 if (!own && (!publicProfile || String(publicProfile.id) !== String(userId) || error)) return <LoadingPage loading={(!publicProfile || String(publicProfile.id) !== String(userId)) && !error} error={error} retry={() => setReload((n) => n + 1)} />;
 return <ProfileScreen profile={own ? profile : publicProfile} isOwnProfile={own} token={session.token} revision={revision} unread={unread} onBack={() => router.canGoBack() ? router.back() : router.replace('/lookup')} onItemPress={(item) => router.push({ pathname: '/detail', params: { id: String(item.id) } })} onEdit={() => router.push('/edit-profile')} onInbox={() => router.push('/inbox')} onSettings={() => router.push('/settings')} onLogout={() => { logout(); router.replace('/login'); }} />;
}
