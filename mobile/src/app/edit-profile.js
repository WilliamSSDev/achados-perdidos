import { useState } from 'react';
import { ActivityIndicator, Pressable, Text, TextInput, View } from 'react-native';
import { Redirect, router } from 'expo-router';
import { useApp } from '../../context/AppContext';
import Page, { ui } from '../../components/Page';
import Avatar from '../../components/Avatar';
import { updateProfile } from '../../services/profileService';
import { pickPhoto } from '../../utils/photo';
import CityPicker from '../../components/CityPicker';
import { isValidCity } from '../../utils/cities';
export default function EditProfile() {
  const { session, profile, setSession, refresh } = useApp();
  const [name, setName] = useState(profile?.name || ''), [city, setCity] = useState(profile?.city || ''), [avatarUrl, setAvatarUrl] = useState(profile?.avatarUrl || null);
  const [error, setError] = useState(''), [busy, setBusy] = useState(false);
  if (!session) return <Redirect href="/login" />;
  async function save() {
    if (!isValidCity(city)) { setError('Selecione uma cidade da lista.'); return; }
    setBusy(true); setError('');
    try {
      const account = await updateProfile(session.token, { name, city, avatarUrl });
      setSession({ ...session, ...account, userId: account.id }); refresh(); router.back();
    } catch (e) { setError(e.message); } finally { setBusy(false); }
  }
  return <Page title="Editar perfil" onBack={() => router.back()}><View style={{ alignItems: 'center' }}><Avatar profile={{ name, avatarUrl }} size={90} /><Pressable onPress={async () => { try { const photo = await pickPhoto(); if (photo) setAvatarUrl(photo); } catch (e) { setError(e.message); } }}><Text style={ui.link}>Escolher foto</Text></Pressable>{Boolean(avatarUrl) && <Pressable onPress={() => setAvatarUrl(null)}><Text style={ui.link}>Remover foto</Text></Pressable>}</View><Text style={ui.label}>Nome completo</Text><TextInput style={ui.input} accessibilityLabel="Nome completo" value={name} onChangeText={setName} maxLength={100} /><Text style={ui.label}>Cidade</Text><CityPicker value={city} onChange={setCity} />{Boolean(error) && <Text style={ui.error}>{error}</Text>}<Pressable style={[ui.button, busy && ui.disabled]} onPress={save} disabled={busy}>{busy ? <ActivityIndicator color="#FFFFFF" /> : <Text style={ui.buttonText}>Salvar alterações</Text>}</Pressable></Page>;
}
