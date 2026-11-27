import { useEffect, useState } from 'react';
import { Redirect, router, useLocalSearchParams } from 'expo-router';
import ContactScreen from '../../screens/ContactScreen';
import { useApp } from '../../context/AppContext';
import { useItem } from '../../hooks/useItem';
import { getProfile } from '../../services/profileService';
import LoadingPage from '../../components/LoadingPage';
export default function Contact() {
 const { peerId } = useLocalSearchParams(); const { session, refresh } = useApp(); const { item, loading, error, retry } = useItem();
 const [peer, setPeer] = useState(null), [peerError, setPeerError] = useState(''), [peerReload, setPeerReload] = useState(0);
 useEffect(() => { if (!session || !peerId) return; let active = true; getProfile(session.token, peerId).then((data) => { if (active) { setPeer(data); setPeerError(''); } }).catch((e) => { if (active) setPeerError(e.message); }); return () => { active = false; }; }, [session, peerId, peerReload]);
 if (!session) return <Redirect href="/login" />;
 if (loading || error || peerError || !item || !peer) return <LoadingPage loading={loading || (!peer && !peerError)} error={error || peerError} retry={() => { retry(); setPeerReload((n) => n + 1); }} />;
 return <ContactScreen item={item} peer={peer} token={session.token} userId={session.userId} onChanged={refresh} onBack={() => router.back()} onProfilePress={() => router.push({ pathname: '/profile', params: { userId: String(peer.id) } })} />;
}
