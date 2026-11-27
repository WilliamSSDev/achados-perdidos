import { useEffect, useRef, useState } from 'react';
import { ActivityIndicator, Pressable, Text, TextInput, View } from 'react-native';
import Page, { ui } from '../components/Page';
import Avatar from '../components/Avatar';
import { getMessages, sendMessage } from '../services/messageService';
import { formatItemDateTime } from '../utils/itemPresentation';
const quickMessages = ['Olá! Vi seu anúncio e tenho informações sobre o item.', 'Podemos combinar a entrega na recepção do campus?'];
export default function ContactScreen({ item, peer, token, userId, onBack, onProfilePress }) {
  const [messages, setMessages] = useState([]);
  const [message, setMessage] = useState('');
  const [loading, setLoading] = useState(true);
  const [sending, setSending] = useState(false);
  const [error, setError] = useState('');
  const [reload, setReload] = useState(0);
  const mounted = useRef(true);
  useEffect(() => {
    mounted.current = true;
    let active = true;
    async function load() {
      try { const data = await getMessages(token, item.id, peer.id); if (active) { setMessages(data); setError(''); } }
      catch (e) { if (active) setError(e.message); }
      finally { if (active) setLoading(false); }
    }
    load(); const timer = setInterval(load, 3000);
    return () => { active = false; mounted.current = false; clearInterval(timer); };
  }, [token, item.id, peer.id, reload]);
  async function send() {
    if (!message.trim() || sending) return;
    setSending(true); setError('');
    try { const saved = await sendMessage(token, { itemId: item.id, recipientId: peer.id, content: message.trim() }); if (mounted.current) { setMessages((current) => [...current.filter((m) => m.id !== saved.id), saved]); setMessage(''); setReload((n) => n + 1); } }
    catch (e) { if (mounted.current) setError(e.message); }
    finally { if (mounted.current) setSending(false); }
  }
  return <Page title="Conversa" subtitle={item.title} onBack={onBack}>
    <View style={[ui.card, { flexDirection: 'row', alignItems: 'center', gap: 12 }]}><Avatar profile={peer} onPress={onProfilePress} /><Text style={[ui.text, { flex: 1 }]}>{peer.name}</Text></View>
    <Text style={[ui.muted, { marginBottom: 16 }]}>Combine a entrega em um local público. Não envie senhas, documentos ou dados bancários.</Text>
    {loading ? <ActivityIndicator color="#2868F0" /> : !messages.length && <Text style={ui.muted}>Inicie a conversa sobre este item.</Text>}
    {messages.map((m) => <View key={m.id} style={[ui.card, { maxWidth: '90%', alignSelf: String(m.senderId) === String(userId) ? 'flex-end' : 'flex-start', backgroundColor: String(m.senderId) === String(userId) ? '#DDE9FF' : '#FFFFFF' }]}><Text style={ui.text}>{m.content}</Text><Text style={ui.muted}>{formatItemDateTime(m.createdAt)}</Text></View>)}
    {!messages.length && quickMessages.map((text) => <Pressable key={text} style={ui.card} onPress={() => setMessage(text)}><Text style={ui.link}>{text}</Text></Pressable>)}
    <Text style={ui.label}>Sua mensagem</Text><TextInput accessibilityLabel="Sua mensagem" value={message} onChangeText={setMessage} multiline maxLength={2000} placeholder="Digite sua mensagem..." style={[ui.input, { minHeight: 90, textAlignVertical: 'top' }]} />
    {error ? <View><Text style={ui.error}>{error}</Text><Pressable onPress={() => setReload((n) => n + 1)}><Text style={ui.link}>Atualizar conversa</Text></Pressable></View> : null}
    <Pressable style={[ui.button, (!message.trim() || sending) && ui.disabled]} onPress={send} disabled={!message.trim() || sending} accessibilityRole="button">{sending ? <ActivityIndicator color="#FFFFFF" /> : <Text style={ui.buttonText}>Enviar mensagem</Text>}</Pressable>
  </Page>;
}
