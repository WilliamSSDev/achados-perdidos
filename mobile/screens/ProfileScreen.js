import { useEffect, useState } from 'react';
import { ActivityIndicator, Pressable, ScrollView, StyleSheet, Text, View } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { StatusBar } from 'expo-status-bar';
import { LinearGradient } from 'expo-linear-gradient';
import Svg, { Path } from 'react-native-svg';
import Avatar from '../components/Avatar';
import { getItems } from '../services/itemService';
import { getProfileItems } from '../utils/profile';
import { ItemCard } from './lookupItemsScreen';

function Icon({ name, color = '#2868F0' }) {
  const paths = {
    edit: 'M12 5H5a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-7M16 3l5 5M10 14l2-6 6-6 4 4-6 6-6 2Z',
    bell: 'M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9M10 21h4',
    settings: 'M9 3h6l1 4 4 1v7l-4 1-1 4H9l-1-4-4-1V8l4-1 1-4ZM12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6Z',
    logout: 'M9 4H4v16h5M13 7l5 5-5 5M8 12h13',
  };
  return <Svg width={20} height={20} viewBox="0 0 24 24" fill="none"><Path d={paths[name]} stroke={color} strokeWidth={1.6} strokeLinecap="round" strokeLinejoin="round" /></Svg>;
}

export default function ProfileScreen({ profile, isOwnProfile, token, onBack, onItemPress, onLogout, onEdit, onInbox, onSettings, unread = 0, revision }) {
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [reload, setReload] = useState(0);
  const [showAll, setShowAll] = useState(false);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError('');
    getItems(token).then((data) => {
      if (active) setItems(getProfileItems(data, profile?.id));
    }).catch(() => {
      if (active) setError('Não foi possível carregar os anúncios.');
    }).finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [token, profile?.id, reload, revision]);

  const returned = items.filter((item) => ['RETURNED', 'RECUPERADO', 'DEVOLVIDO'].includes(item.status)).length;
  const actions = [{ key: 'notifications', icon: 'bell', label: unread ? 'Mensagens (' + unread + ')' : 'Mensagens' }, { key: 'settings', icon: 'settings', label: 'Configurações' }];

  return (
    <SafeAreaView style={styles.safeArea}>
      <StatusBar style="light" />
      <View style={styles.frame}>
        <ScrollView showsVerticalScrollIndicator={false} contentContainerStyle={styles.scroll}>
          <LinearGradient colors={['#2463EB', '#233CB0']} style={styles.header}>
            <View style={styles.backRow}><Pressable onPress={onBack} accessibilityRole="button" accessibilityLabel="Voltar" style={styles.back}><Text style={styles.backText}>‹</Text></Pressable></View>
            <Avatar profile={profile} size={80} />
            <Text style={styles.name}>{profile?.name || 'Meu perfil'}</Text>
            {isOwnProfile && profile?.email ? <Text style={styles.email}>{profile.email}</Text> : null}
            {Boolean(profile?.city) && <Text style={styles.email}>{profile.city}</Text>}
            <View style={styles.stats}>
              {[{ value: loading || error ? '—' : items.length, label: 'Anúncios' }, { value: loading || error ? '—' : returned, label: 'Devolvidos' }, { value: loading || error ? '—' : items.filter((item) => ['FOUND', 'ENCONTRADO'].includes(item.status)).length, label: 'Encontrados' }].map(({ value, label }) => <View key={label} style={styles.stat}><Text style={styles.statValue}>{value}</Text><Text style={styles.statLabel}>{label}</Text></View>)}
            </View>
          </LinearGradient>
          <View style={styles.body}>
            {isOwnProfile && <Pressable style={styles.edit} onPress={onEdit} accessibilityRole="button"><Icon name="edit" /><Text style={styles.link}>Editar perfil</Text></Pressable>}
            <View style={styles.sectionRow}><Text style={styles.sectionTitle}>{isOwnProfile ? 'Meus anúncios' : 'Anúncios'}</Text>{items.length > 2 && <Pressable onPress={() => setShowAll(!showAll)} accessibilityRole="button" style={styles.seeAll}><Text style={styles.link}>{showAll ? 'Ver menos' : 'Ver todos'}</Text></Pressable>}</View>
            {loading ? <ActivityIndicator color="#2868F0" style={styles.loading} accessibilityLabel="Carregando anúncios" /> : error ? <View style={styles.notice}><Text style={styles.noticeText}>{error}</Text><Pressable onPress={() => setReload((value) => value + 1)} accessibilityRole="button"><Text style={styles.link}>Tentar novamente</Text></Pressable></View> : items.length ? (showAll ? items : items.slice(0, 2)).map((item) => <ItemCard key={item.id} item={item} onPress={onItemPress} />) : <View style={styles.notice}><Text style={styles.noticeTitle}>Nenhum anúncio para exibir</Text><Text style={styles.noticeText}>Os anúncios vinculados a este perfil aparecerão aqui.</Text></View>}
            {isOwnProfile && <View style={styles.actions}>{actions.map(({ key, icon, label }) => <Pressable key={key} style={styles.action} onPress={key === 'notifications' ? onInbox : onSettings} accessibilityRole="button"><View style={styles.iconCircle}><Icon name={icon} /></View><Text style={styles.actionLabel}>{label}</Text><Text style={styles.chevron}>›</Text></Pressable>)}<Pressable style={[styles.action, styles.logout]} onPress={onLogout} accessibilityRole="button"><View style={[styles.iconCircle, styles.logoutIcon]}><Icon name="logout" color="#F33D48" /></View><Text style={[styles.actionLabel, styles.logoutText]}>Sair</Text></Pressable></View>}
          </View>
        </ScrollView>
      </View>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  safeArea: { flex: 1, backgroundColor: '#233CB0', alignItems: 'center' },
  frame: { flex: 1, width: '100%', maxWidth: 560, backgroundColor: '#F0F4FF' },
  scroll: { flexGrow: 1 },
  header: { alignItems: 'center', paddingHorizontal: 24, paddingTop: 12, paddingBottom: 32 },
  backRow: { width: '100%', marginBottom: -40 },
  back: { width: 44, height: 44, borderRadius: 16, backgroundColor: '#FFFFFF30', alignItems: 'center', justifyContent: 'center' },
  backText: { color: '#FFFFFF', fontSize: 32, lineHeight: 36 },
  name: { color: '#FFFFFF', fontSize: 22, fontWeight: '800', textAlign: 'center', marginTop: 14, paddingHorizontal: 32 },
  email: { color: '#E0EBFF', fontSize: 14, textAlign: 'center', marginTop: 6, flexShrink: 1 },
  verification: { flexDirection: 'row', alignItems: 'center', gap: 5, marginTop: 10 },
  dot: { width: 8, height: 8, borderRadius: 4, backgroundColor: '#46D890' },
  pendingDot: { backgroundColor: '#FFDC89' },
  verificationText: { color: '#E0EBFF', fontSize: 12 },
  stats: { width: '100%', flexDirection: 'row', marginTop: 26 },
  stat: { flex: 1, alignItems: 'center', gap: 4 },
  statValue: { color: '#FFFFFF', fontSize: 22, fontWeight: '800' },
  statLabel: { color: '#DCE7FF', fontSize: 12, textAlign: 'center' },
  body: { padding: 24, paddingBottom: 32 },
  edit: { minHeight: 48, borderWidth: 1, borderColor: '#BED5FF', borderRadius: 17, flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 10, padding: 12, marginBottom: 18 },
  link: { color: '#165DDE', fontSize: 14, fontWeight: '500' },
  sectionRow: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 12, marginBottom: 14, minHeight: 32 },
  sectionTitle: { color: '#07152D', fontSize: 16, fontWeight: '600', flexShrink: 1 },
  seeAll: { minHeight: 44, justifyContent: 'center' },
  loading: { padding: 24 },
  notice: { padding: 18, backgroundColor: '#FFFFFF', borderRadius: 18, marginBottom: 14, gap: 10 },
  noticeTitle: { color: '#14213A', fontSize: 14, fontWeight: '600' },
  noticeText: { color: '#64748B', fontSize: 13, lineHeight: 20 },
  actions: { gap: 8, marginTop: 8 },
  action: { minHeight: 70, backgroundColor: '#FFFFFF', borderRadius: 20, padding: 16, flexDirection: 'row', alignItems: 'center', gap: 12 },
  iconCircle: { width: 38, height: 38, borderRadius: 19, backgroundColor: '#EFF5FF', alignItems: 'center', justifyContent: 'center' },
  actionLabel: { color: '#07152D', fontSize: 14, flex: 1 },
  chevron: { color: '#94A3B8', fontSize: 24 },
  logout: { backgroundColor: '#FFF2F3' },
  logoutIcon: { backgroundColor: '#FFE2E5' },
  logoutText: { color: '#E52D3C' },
});
