import { useEffect, useState } from 'react';
import { ActivityIndicator, Pressable, Text, View } from 'react-native';
import { Redirect, router } from 'expo-router';
import { useApp } from '../../context/AppContext';
import Page, { ui } from '../../components/Page';
import Avatar from '../../components/Avatar';
import { getInbox } from '../../services/messageService';
export default function Inbox() {
  const { session } = useApp();
  const [threads, setThreads] = useState([]), [loading, setLoading] = useState(true), [error, setError] = useState(''), [reload, setReload] = useState(0);
  useEffect(() => {
    if (!session) return;
    let active = true;
    async function load() { try { const data = await getInbox(session.token); if (active) { setThreads(data); setError(''); } } catch (e) { if (active) setError(e.message); } finally { if (active) setLoading(false); } }
    load(); const timer = setInterval(load, 3000); return () => { active = false; clearInterval(timer); };
  }, [session, reload]);
  if (!session) return <Redirect href="/login" />;
  return <Page title="Mensagens" subtitle="Conversas sobre seus anúncios e interesses" onBack={() => router.back()}>
    {loading && <ActivityIndicator color="#2868F0" />}{Boolean(error) && <Text style={ui.error}>{error}</Text>}
    {!loading && !error && !threads.length && <View style={ui.card}><Text style={ui.text}>Nenhuma conversa por enquanto</Text><Text style={ui.muted}>Abra um anúncio de outra pessoa para entrar em contato.</Text></View>}
    {threads.map((thread) => <Pressable key={thread.itemId + ':' + thread.peer.id} style={ui.card} onPress={() => router.push({ pathname: '/contact', params: { id: String(thread.itemId), peerId: String(thread.peer.id) } })}><View style={{ flexDirection: 'row', alignItems: 'center', gap: 10 }}><Avatar profile={thread.peer} /><Text style={[ui.text, { flex: 1, fontWeight: '700' }]}>{thread.peer.name}</Text>{thread.unread > 0 && <Text style={ui.link}>{thread.unread} nova(s)</Text>}</View><Text style={ui.text}>{thread.itemTitle}</Text><Text style={ui.muted} numberOfLines={2}>{thread.lastMessage}</Text></Pressable>)}
    <Pressable onPress={() => setReload((n) => n + 1)}><Text style={ui.link}>Atualizar mensagens</Text></Pressable>
  </Page>;
}
