import { SafeAreaView } from 'react-native-safe-area-context';
import { useEffect, useState } from 'react';
import { Platform, ActivityIndicator, Image, Pressable, ScrollView, StyleSheet, Text, TextInput, View } from 'react-native';
import { KeyboardAwareScrollView } from 'react-native-keyboard-controller';
import { StatusBar } from 'expo-status-bar';
import { pickPhoto } from '../utils/photo';
import { updateItem, createItem } from '../services/itemService';
import { ensureLocal, getLocals } from '../services/localService';

import { categories, formatItemDateTime, formatCurrentDateTime, parseItemDateTime } from '../utils/itemPresentation';

export default function PublishItemScreen({ token, userId, onBack, onCreated, item }) {
  const [localId, setLocalId] = useState(item?.localId || null);
  const [status, setStatus] = useState(item?.status === 'ENCONTRADO' || item?.status === 'FOUND' ? 'FOUND' : 'LOST');
  const [title, setTitle] = useState(item?.title || '');
  const [category, setCategory] = useState(item?.category || 'ELECTRONICS');
  const [location, setLocation] = useState(item?.location || '');
  const [imageUrl, setImageUrl] = useState(item?.imageUrl || null);
  const [locals, setLocals] = useState([]);
  const [showLocalOptions, setShowLocalOptions] = useState(false);
  const [registeredAt, setRegisteredAt] = useState(() => item?.registeredAt ? formatItemDateTime(item.registeredAt) : formatCurrentDateTime());
  const [description, setDescription] = useState(item?.description || '');
  const [error, setError] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);

  useEffect(() => {
    let isMounted = true;
    getLocals(token)
      .then((loadedLocals) => {
        if (isMounted) setLocals(loadedLocals);
      })
      .catch((requestError) => {
        if (isMounted) setError(requestError.message || 'Não foi possível carregar os locais.');
      });
    return () => {
      isMounted = false;
    };
  }, [token]);

  const submit = async () => {
    if (isSubmitting) return;
    if (!title.trim() || !location.trim() || !description.trim()) {
      setError('Preencha nome, local e descrição.');
      return;
    }
    if (!token || !userId) {
      setError('Usuário não identificado para este cadastro.');
      return;
    }
    if (!location.trim()) {
      setError('Selecione ou informe um local.');
      return;
    }
    let parsedRegisteredAt;
    try {
      parsedRegisteredAt = parseItemDateTime(registeredAt);
    } catch (validationError) {
      setError(validationError.message);
      return;
    }
    setIsSubmitting(true);
    setError('');
    try {
      const selectedLocal = localId
        ? { id: localId }
        : await ensureLocal(token, location.trim());
      const payload = { title: title.trim(), description: description.trim(), category, status, registeredAt: parsedRegisteredAt, location: location.trim(), imageUrl, userId, localId: selectedLocal.id };
      const saved = item ? await updateItem(token, item.id, payload) : await createItem(token, payload);
      onCreated?.(saved);
    } catch (requestError) {
      setError(requestError.message || 'Não foi possível publicar o item.');
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <SafeAreaView style={styles.safeArea}>
      <StatusBar style="dark" />
      <View style={styles.phoneFrame}>
        <KeyboardAwareScrollView
          style={styles.scroll}
          contentContainerStyle={styles.content}
          bottomOffset={24}
          mode="insets"
          keyboardShouldPersistTaps="handled"
          keyboardDismissMode={Platform.OS === 'ios' ? 'interactive' : 'on-drag'}
        >
          <View style={styles.heading}><Pressable onPress={onBack}><Text style={styles.backText}>‹</Text></Pressable><View style={{ flex: 1, minWidth: 0 }}><Text style={styles.title}>{item ? 'Editar anúncio' : 'Publicar item'}</Text><Text style={styles.subtitle}>Preencha as informações do item</Text></View></View>
          <View style={styles.segmented}><Pressable style={[styles.segment, status === 'LOST' && styles.segmentActive]} onPress={() => setStatus('LOST')}><Text style={styles.segmentText}>😢 Perdi algo</Text></Pressable><Pressable style={[styles.segment, status === 'FOUND' && styles.segmentActive]} onPress={() => setStatus('FOUND')}><Text style={styles.segmentText}>🎉 Encontrei algo</Text></Pressable></View>
          <Text style={styles.label}>Nome do item</Text><TextInput value={title} onChangeText={setTitle} maxLength={120} placeholder="Ex: Carteira marrom de couro" placeholderTextColor="#8B97AA" style={styles.input} />
          <Pressable style={styles.localOption} onPress={async () => { try { const photo = await pickPhoto(); if (photo) setImageUrl(photo); } catch (e) { setError(e.message); } }} accessibilityRole="button"><Text style={styles.selectedText}>{imageUrl ? 'Trocar foto' : 'Adicionar foto (opcional)'}</Text></Pressable>
          {Boolean(imageUrl) && <View><Image source={{ uri: imageUrl }} style={{ width: '100%', height: 160, borderRadius: 16 }} /><Pressable onPress={() => setImageUrl(null)}><Text style={styles.error}>Remover foto</Text></Pressable></View>}
          <Text style={styles.label}>Categoria</Text><ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.categoryRow}>{categories.map(({ value, label }) => <Pressable key={value} style={[styles.category, category === value && styles.categoryActive]} onPress={() => setCategory(value)}><Text style={[styles.categoryText, category === value && styles.categoryTextActive]}>{label}</Text></Pressable>)}</ScrollView>
          <Text style={styles.label}>Local</Text>
          <Pressable style={[styles.input, { justifyContent: 'center', minHeight: 50, height: 'auto', paddingVertical: 12 }]} onPress={() => setShowLocalOptions((visible) => !visible)}>
            <Text style={location ? styles.selectedText : styles.placeholderText}>{location || 'Selecione um local'}</Text>
          </Pressable>
          {showLocalOptions && <View style={styles.localOptions}>
            {locals.map((local) => <Pressable key={local.id} style={styles.localOption} onPress={() => { setLocation(local.name); setLocalId(local.id); setShowLocalOptions(false); }}><Text style={styles.selectedText}>{local.name}</Text></Pressable>)}
            <TextInput value={location && !localId ? location : ''} onChangeText={(value) => { setLocation(value); setLocalId(null); }} placeholder="Novo local" placeholderTextColor="#8B97AA" style={styles.newLocalInput} />
          </View>}
          <Text style={styles.label}>Data e hora aproximadas (DD/MM/AAAA HH:mm)</Text><TextInput value={registeredAt} onChangeText={setRegisteredAt} placeholder="Ex: 08/11/2026 14:30" placeholderTextColor="#8B97AA" style={styles.input} autoCapitalize="none" maxLength={16} accessibilityLabel="Data e hora aproximadas, dia/mês/ano hora:minuto" />
          <View>
            <Text style={styles.label}>Descrição</Text>
            <TextInput
              value={description}
              onChangeText={setDescription}
              maxLength={2000}
              placeholder="Descreva o item..."
              placeholderTextColor="#8B97AA"
              accessibilityLabel="Descrição do item"
              multiline
              style={[styles.input, styles.description]}
            />
          </View>
          {Boolean(error) && <Text style={styles.error}>{error}</Text>}
          <Pressable style={[styles.primaryButton, isSubmitting && styles.disabled]} onPress={submit} disabled={isSubmitting}>{isSubmitting ? <ActivityIndicator color="#FFFFFF" /> : <Text style={styles.primaryButtonText}>{item ? 'Salvar alterações' : 'Publicar item'}</Text>}</Pressable>
        </KeyboardAwareScrollView>
      </View>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  safeArea: { flex: 1, backgroundColor: '#F0F4FF', alignItems: 'center', justifyContent: 'center' },
  phoneFrame: { flex: 1, width: '100%', maxWidth: 560, backgroundColor: '#F0F4FF', borderRadius: 0, overflow: 'hidden' },
  scroll: { flex: 1 },
  content: { padding: 20, paddingTop: 42, paddingBottom: 32 },
  heading: { flexDirection: 'row', alignItems: 'flex-start', marginBottom: 24 },
  backText: { color: '#0E5DE5', fontSize: 30, lineHeight: 30, marginRight: 22 },
  title: { color: '#07152D', fontSize: 20, fontWeight: '800' },
  subtitle: { color: '#6A7A93', fontSize: 13, marginTop: 3 },
  segmented: { flexDirection: 'row', gap: 10, marginBottom: 22 },
  segment: { flex: 1, height: 46, borderRadius: 16, backgroundColor: '#FFFFFF', alignItems: 'center', justifyContent: 'center' },
  segmentActive: { backgroundColor: '#FFF0BD', borderWidth: 2, borderColor: '#FFCA28' },
  segmentText: { color: '#8B5B00', fontSize: 13 },
  label: { color: '#07152D', fontSize: 14, marginBottom: 8, marginTop: 6 },
  input: { height: 50, backgroundColor: '#F8FBFF', borderWidth: 1, borderColor: '#D4E2FF', borderRadius: 14, paddingHorizontal: 14, color: '#07152D', fontSize: 14, marginBottom: 12 },
  selectedText: { color: '#07152D', fontSize: 14 },
  placeholderText: { color: '#8B97AA', fontSize: 14 },
  localOptions: { backgroundColor: '#FFFFFF', borderRadius: 14, marginTop: -8, marginBottom: 12, padding: 8 },
  localOption: { padding: 12, borderBottomWidth: 1, borderBottomColor: '#E7EEFC' },
  newLocalInput: { height: 44, paddingHorizontal: 10, color: '#07152D', fontSize: 14 },
  categoryRow: { gap: 8, paddingBottom: 8 },
  category: { paddingHorizontal: 13, paddingVertical: 9, borderRadius: 18, backgroundColor: '#FFFFFF' },
  categoryActive: { backgroundColor: '#2868F0' },
  categoryText: { color: '#2868F0', fontSize: 11 },
  categoryTextActive: { color: '#FFFFFF', fontWeight: '700' },
  description: { height: 110, textAlignVertical: 'top', paddingTop: 14 },
  error: { color: '#C43D3D', fontSize: 13, lineHeight: 18, marginBottom: 12 },
  primaryButton: { minHeight: 54, padding: 12, borderRadius: 16, backgroundColor: '#0E5DE5', alignItems: 'center', justifyContent: 'center' },
  disabled: { opacity: 0.7 },
  primaryButtonText: { color: '#FFFFFF', fontSize: 16, fontWeight: '800' },
});
