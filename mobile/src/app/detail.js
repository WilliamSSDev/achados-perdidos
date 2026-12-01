import { Redirect, router } from 'expo-router';
import ItemDetailScreen from '../../screens/ItemDetailScreen';
import { useApp } from '../../context/AppContext';
import { useItem } from '../../hooks/useItem';
import LoadingPage from '../../components/LoadingPage';
export default function Detail() {
 const { session, refresh, setSelectedItem } = useApp(); const { item, loading, error, retry } = useItem();
 function handleDeleted() {
  setSelectedItem(null);
  router.replace('/lookup');
  refresh();
 }
 if (!session) return <Redirect href="/login" />;
 if (loading || error || !item) return <LoadingPage loading={loading} error={error} retry={retry} />;
 return <ItemDetailScreen item={item} token={session.token} userId={session.userId} onChanged={refresh} onDeleted={handleDeleted} onEdit={() => router.push({ pathname: '/edit-item', params: { id: String(item.id) } })} onBack={() => router.canGoBack() ? router.back() : router.replace('/lookup')} onContact={() => router.push({ pathname: '/contact', params: { id: String(item.id), peerId: String(item.user.id) } })} onProfilePress={() => router.push({ pathname: '/profile', params: { userId: String(item.user.id) } })} />;
}
