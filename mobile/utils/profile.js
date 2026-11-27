export function getInitials(name = '') {
  return name.trim().split(/\s+/).filter(Boolean).slice(0, 2).map((part) => part[0]).join('').toUpperCase() || '?';
}

export function getItemOwner(item) {
  const owner = item?.user || item?.owner || {};
  return {
    id: owner.id ?? item?.userId ?? null,
    name: owner.name || item?.userName || 'Anunciante',
    avatarUrl: owner.avatarUrl || null,
    verified: owner.verified === true,
  };
}

export function getProfileItems(items, userId) {
  if (userId == null) return [];
  return items.filter((item) => {
    const ownerId = getItemOwner(item).id;
    return ownerId != null && String(ownerId) === String(userId);
  });
}
