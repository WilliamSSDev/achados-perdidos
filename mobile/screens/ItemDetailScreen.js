import { useState } from 'react';
import { deleteItem, recoverItem } from '../services/itemService';
import { SafeAreaView } from 'react-native-safe-area-context';
import { Image, Pressable, ScrollView, StyleSheet, Text, View } from 'react-native';
import Avatar from '../components/Avatar';
import { getItemOwner } from '../utils/profile';
import { StatusBar } from 'expo-status-bar';
import { formatItemDateTime, getCategoryLabel, getStatusLabel } from '../utils/itemPresentation';

export default function ItemDetailScreen({ item, onBack, onContact, onProfilePress, token, userId, onChanged, onEdit, onDeleted }) {
  const [confirm, setConfirm] = useState(false), [busy, setBusy] = useState(false), [error, setError] = useState('');
  const [confirmDelete, setConfirmDelete] = useState(false);
  if (!item) return null;
  const own = String(item.user.id) === String(userId);
  const returned = item.status === 'RECUPERADO';
  async function recover() { setBusy(true); setError(''); try { await recoverItem(token, item.id); setConfirm(false); onChanged(); } catch (e) { setError(e.message); } finally { setBusy(false); } }
  async function remove() {
    if (busy) return;
    setBusy(true);
    setError('');
    try {
      await deleteItem(token, item.id);
    } catch (e) {
      setError(e.message);
      setBusy(false);
      return;
    }
    onDeleted();
  }

  return (
    <SafeAreaView style={styles.safeArea}>
      <StatusBar style="dark" />
      <View style={styles.phoneFrame}>
        <ScrollView contentContainerStyle={styles.content} showsVerticalScrollIndicator={false}>
          <Pressable style={styles.backButton} onPress={onBack} disabled={busy}><Text style={styles.backText}>‹</Text></Pressable>
          {item.imageUrl ? <Image source={{ uri: item.imageUrl }} style={styles.heroImage} resizeMode="cover" /> : <View style={[styles.heroImage, styles.imageFallback]}><Text style={styles.fallbackText}>Sem foto</Text></View>}
          <Text style={[styles.status, { backgroundColor: returned ? '#E7ECFF' : ['PERDIDO', 'LOST'].includes(item.status) ? '#FFF0BC' : '#D1F7DF', color: returned ? '#1756D6' : ['PERDIDO', 'LOST'].includes(item.status) ? '#B95E00' : '#07864E' }]}>{getStatusLabel(item.status)}</Text>
          <Text style={styles.title}>{item.title}</Text>
          <View style={styles.infoRow}><View style={styles.infoCard}><Text style={styles.caption}>Categoria</Text><Text style={styles.value}>{getCategoryLabel(item.category)}</Text></View><View style={styles.infoCard}><Text style={styles.caption}>Data e hora</Text><Text style={styles.value}>{formatItemDateTime(item.registeredAt)}</Text></View></View>
          <View style={styles.infoCard}><Text style={styles.caption}>Local</Text><Text style={styles.value}>{item.location || 'Não informado'}</Text></View>
          <View style={styles.description}><Text style={styles.sectionTitle}>Descrição</Text><Text style={styles.descriptionText}>{item.description || 'Sem descrição disponível.'}</Text></View>
          <View style={{ flexDirection: 'row', alignItems: 'center', gap: 12, marginBottom: 20 }}><Avatar profile={getItemOwner(item)} onPress={onProfilePress} /><View style={{ flex: 1 }}><Text style={styles.caption}>Anunciante</Text><Text style={styles.value}>{getItemOwner(item).name}</Text></View></View>
          {error ? <Text style={{ color: '#BB2039', marginBottom: 12 }}>{error}</Text> : null}
          {returned ? <Text style={styles.descriptionText}>Este item já foi recuperado.</Text> : own && !confirmDelete ? <View>
            <Pressable style={styles.primaryButton} onPress={onEdit} disabled={busy}><Text style={styles.primaryButtonText}>Editar anúncio</Text></Pressable>
            {!confirm ? <Pressable style={[styles.primaryButton, { marginTop: 12, backgroundColor: '#087548' }]} onPress={() => setConfirm(true)}><Text style={styles.primaryButtonText}>Marcar como recuperado</Text></Pressable> : <View style={[styles.description, { marginTop: 16 }]}><Text style={styles.descriptionText}>Confirma que o item foi recuperado? O anúncio será encerrado e não poderá ser editado.</Text><Pressable style={styles.primaryButton} onPress={recover} disabled={busy}><Text style={styles.primaryButtonText}>{busy ? 'Salvando...' : 'Confirmar recuperação'}</Text></Pressable><Pressable onPress={() => setConfirm(false)} disabled={busy}><Text style={[styles.value, { padding: 14, textAlign: 'center' }]}>Cancelar</Text></Pressable></View>}
          </View> : !own ? <Pressable style={styles.primaryButton} onPress={onContact}><Text style={styles.primaryButtonText}>Entrar em contato</Text></Pressable> : null}
          {own && (confirmDelete ? <View style={[styles.description, { marginTop: 16 }]}>
            <Text style={styles.descriptionText}>Confirma a exclusão deste anúncio? Ele deixará de aparecer na lista de itens.</Text>
            <Pressable accessibilityRole="button" style={[styles.primaryButton, styles.deleteButton]} onPress={remove} disabled={busy}><Text style={styles.primaryButtonText}>{busy ? 'Excluindo...' : 'Confirmar exclusão'}</Text></Pressable>
            <Pressable accessibilityRole="button" onPress={() => setConfirmDelete(false)} disabled={busy}><Text style={[styles.value, { padding: 14, textAlign: 'center' }]}>Cancelar</Text></Pressable>
          </View> : <Pressable accessibilityRole="button" style={[styles.primaryButton, styles.deleteButton]} disabled={busy} onPress={() => { setConfirm(false); setError(''); setConfirmDelete(true); }}><Text style={styles.primaryButtonText}>Excluir anúncio</Text></Pressable>)}
        </ScrollView>
      </View>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  safeArea: { flex: 1, backgroundColor: '#F0F4FF', alignItems: 'center', justifyContent: 'center' },
  phoneFrame: { flex: 1, width: '100%', maxWidth: 560, backgroundColor: '#F0F4FF', borderRadius: 0, overflow: 'hidden' },
  content: { padding: 20, paddingTop: 42, paddingBottom: 32 },
  backButton: { width: 40, height: 40, borderRadius: 20, backgroundColor: '#FFFFFF', alignItems: 'center', justifyContent: 'center', marginBottom: 10 },
  backText: { color: '#0E5DE5', fontSize: 30, lineHeight: 32 },
  heroImage: { width: '100%', height: 220, borderRadius: 20, backgroundColor: '#DCE5F7' },
  imageFallback: { alignItems: 'center', justifyContent: 'center' },
  fallbackText: { color: '#70809B' },
  status: { alignSelf: 'flex-start', marginTop: -16, marginLeft: 12, paddingHorizontal: 11, paddingVertical: 5, borderRadius: 14, backgroundColor: '#D1F7DF', color: '#07864E', fontSize: 12, fontWeight: '700' },
  title: { color: '#07152D', fontSize: 24, fontWeight: '800', marginTop: 18, marginBottom: 16 },
  infoRow: { flexDirection: 'row', flexWrap: 'wrap', gap: 12 },
  infoCard: { flexGrow: 1, flexBasis: 140, minWidth: 0, backgroundColor: '#FFFFFF', borderRadius: 16, padding: 15, marginBottom: 14 },
  caption: { color: '#8B97AA', fontSize: 12, marginBottom: 4 },
  value: { color: '#07152D', fontSize: 14 },
  description: { backgroundColor: '#FFFFFF', borderRadius: 18, padding: 16, marginBottom: 20 },
  sectionTitle: { color: '#07152D', fontSize: 14, fontWeight: '700', marginBottom: 10 },
  descriptionText: { color: '#41516D', fontSize: 15, lineHeight: 23 },
  primaryButton: { minHeight: 54, padding: 12, borderRadius: 16, backgroundColor: '#0E5DE5', alignItems: 'center', justifyContent: 'center' },
  primaryButtonText: { color: '#FFFFFF', fontSize: 16, fontWeight: '800' },
  deleteButton: { backgroundColor: '#BB2039', marginTop: 12 },
});
