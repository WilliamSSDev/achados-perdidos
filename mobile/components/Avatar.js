import { useState } from 'react';
import { Image, Pressable, StyleSheet, Text, View } from 'react-native';
import { getInitials } from '../utils/profile';

export default function Avatar({ profile, size = 44, onPress }) {
  const [failedUri, setFailedUri] = useState(null);
  const content = profile?.avatarUrl && failedUri !== profile.avatarUrl
    ? <Image source={{ uri: profile.avatarUrl }} style={styles.image} onError={() => setFailedUri(profile.avatarUrl)} />
    : <Text style={[styles.initials, { fontSize: size * 0.3 }]}>{getInitials(profile?.name)}</Text>;
  const style = [styles.avatar, { width: size, height: size, borderRadius: size / 2 }];
  return onPress
    ? <Pressable onPress={onPress} style={style} accessibilityRole="button" accessibilityLabel={`Ver perfil de ${profile?.name || 'usuário'}`}>{content}</Pressable>
    : <View style={style} accessibilityLabel={profile?.name}>{content}</View>;
}

const styles = StyleSheet.create({
  avatar: { flexShrink: 0, overflow: 'hidden', backgroundColor: '#DCE7FF', borderWidth: 3, borderColor: '#A9C4FF', alignItems: 'center', justifyContent: 'center' },
  image: { width: '100%', height: '100%' },
  initials: { color: '#2150CA', fontWeight: '800' },
});
