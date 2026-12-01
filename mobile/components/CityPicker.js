import { useEffect, useRef, useState } from 'react';
import { Pressable, ScrollView, StyleSheet, Text, TextInput, View } from 'react-native';
import { cityLabel, searchCities } from '../utils/cities';

export default function CityPicker({ value, onChange, inputRef, onSubmitEditing, Icon }) {
  const [query, setQuery] = useState(cityLabel(value));
  const [open, setOpen] = useState(false);
  const blurTimer = useRef(null);
  const matches = searchCities(query);

  useEffect(() => () => clearTimeout(blurTimer.current), []);

  function select(city) {
    clearTimeout(blurTimer.current);
    onChange(city.value);
    setQuery(city.label);
    setOpen(false);
  }

  return (
    <View>
      <View style={[styles.field, open && styles.focused]}>
        {Icon && <Icon />}
        <TextInput
          ref={inputRef}
          style={styles.input}
          accessibilityLabel="Cidade"
          accessibilityHint="Digite para buscar e selecione uma opção da lista."
          accessibilityState={{ expanded: open }}
          placeholder="Digite para buscar"
          placeholderTextColor="#909DB7"
          value={query}
          maxLength={100}
          autoCorrect={false}
          onFocus={() => { clearTimeout(blurTimer.current); setOpen(true); }}
          onBlur={() => { blurTimer.current = setTimeout(() => setOpen(false), 180); }}
          onChangeText={(text) => {
            // An edited label must be selected again before it can be submitted.
            onChange('');
            setQuery(text);
            setOpen(true);
          }}
          onSubmitEditing={() => {
            if (matches.length) { select(matches[0]); onSubmitEditing?.(); }
          }}
          returnKeyType="done"
        />
        <Pressable accessibilityRole="button" accessibilityLabel={open ? 'Fechar opções de cidade' : 'Mostrar opções de cidade'} onPress={() => {
          clearTimeout(blurTimer.current);
          if (!open) setQuery('');
          setOpen(!open);
        }} style={styles.toggle}><Text style={styles.arrow}>{open ? '▴' : '▾'}</Text></Pressable>
      </View>
      {open && (
        <ScrollView style={styles.menu} nestedScrollEnabled keyboardShouldPersistTaps="handled">
          {matches.map((city) => (
            <Pressable key={city.value} accessibilityRole="button" accessibilityLabel={city.label}
              accessibilityState={{ selected: city.value === value }}
              onPress={() => select(city)} style={({ pressed }) => [styles.option, (pressed || city.value === value) && styles.selected]}>
              <Text style={styles.optionText}>{city.label}</Text>
            </Pressable>
          ))}
          {!matches.length && <Text style={styles.empty}>Nenhuma opção encontrada. Tente outro nome.</Text>}
        </ScrollView>
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  field: { minHeight: 54, flexDirection: 'row', alignItems: 'center', gap: 10, paddingLeft: 14, borderWidth: 1, borderColor: '#C9D8F2', borderRadius: 14, backgroundColor: '#FFFFFF' },
  focused: { borderColor: '#2868F0' },
  input: { flex: 1, minWidth: 0, paddingVertical: 14, color: '#07152D', fontSize: 15 },
  toggle: { minWidth: 44, minHeight: 48, alignItems: 'center', justifyContent: 'center' },
  arrow: { color: '#2868F0', fontSize: 20 },
  menu: { maxHeight: 220, marginTop: 4, borderWidth: 1, borderColor: '#C9D8F2', borderRadius: 14, backgroundColor: '#FFFFFF' },
  option: { paddingHorizontal: 16, paddingVertical: 14, minHeight: 48 },
  selected: { backgroundColor: '#EAF1FF' },
  optionText: { fontSize: 15, color: '#14213A' },
  empty: { padding: 16, color: '#64748B' },
});
