import { useEffect, useState } from 'react';
import { useLocalSearchParams } from 'expo-router';
import { useApp } from '../context/AppContext';
import { getItem } from '../services/itemService';
export function useItem() {
 const { id } = useLocalSearchParams(); const { session, selectedItem, revision } = useApp();
 const itemId = id || selectedItem?.id;
 const [item, setItem] = useState(null), [error, setError] = useState(''), [loading, setLoading] = useState(true), [reload, setReload] = useState(0);
 useEffect(() => {
  if (!session || !itemId) { setLoading(false); return; }
  let active = true; setLoading(true); setError('');
  getItem(session.token, itemId).then((data) => { if (active) setItem(data); }).catch((e) => { if (active) setError(e.message); }).finally(() => { if (active) setLoading(false); });
  return () => { active = false; };
 }, [session, itemId, revision, reload]);
 return { item: item && String(item.id) === String(itemId) ? item : null, loading, error, retry: () => setReload((n) => n + 1) };
}
