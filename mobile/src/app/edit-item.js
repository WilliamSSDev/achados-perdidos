import { Redirect, router } from 'expo-router';
import PublishItemScreen from '../../screens/PublishItemScreen';
import { useApp } from '../../context/AppContext';
import { useItem } from '../../hooks/useItem';
import LoadingPage from '../../components/LoadingPage';
export default function EditItem() {
 const { session, refresh } = useApp(); const { item, loading, error, retry } = useItem();
 if (!session) return <Redirect href="/login" />;
 if (loading || error || !item) return <LoadingPage loading={loading} error={error} retry={retry} />;
 if (String(item.user.id) !== String(session.userId) || item.status === 'RECUPERADO') return <Redirect href={{ pathname: '/detail', params: { id: String(item.id) } }} />;
 return <PublishItemScreen key={item.id} item={item} token={session.token} userId={session.userId} onBack={() => router.back()} onCreated={() => { refresh(); router.back(); }} />;
}
