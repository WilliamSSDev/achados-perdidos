import * as ImagePicker from 'expo-image-picker';
export async function pickPhoto() {
  const result = await ImagePicker.launchImageLibraryAsync({ mediaTypes: ['images'], allowsEditing: true, quality: 0.45, base64: true });
  if (result.canceled) return null;
  const asset = result.assets[0];
  if (!asset.base64 || asset.base64.length > 1400000) throw new Error('Escolha uma imagem de até 1 MB.');
  const mime = asset.mimeType || 'image/jpeg';
  if (!['image/jpeg', 'image/png', 'image/webp'].includes(mime)) throw new Error('Escolha uma imagem JPEG, PNG ou WebP.');
  return 'data:' + mime + ';base64,' + asset.base64;
}
