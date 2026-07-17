const activeTasks = {};

function taskId(id) {
  return String(id || '').trim();
}

export function setActiveDownloadTask(id, entry = {}) {
  const key = taskId(id);
  if (!key) {
    return null;
  }
  activeTasks[key] = {
    ...(activeTasks[key] || {}),
    ...entry,
    id: key,
    updatedAt: Date.now()
  };
  return activeTasks[key];
}

export function getActiveDownloadTask(id) {
  return activeTasks[taskId(id)] || null;
}

export function removeActiveDownloadTask(id) {
  const key = taskId(id);
  if (key) {
    delete activeTasks[key];
  }
}

export function abortActiveDownloadTask(id) {
  const entry = getActiveDownloadTask(id);
  const task = entry?.task;
  if (task && typeof task.abort === 'function') {
    task.abort();
  }
  removeActiveDownloadTask(id);
}

export function pauseActiveDownloadTask(id) {
  const entry = getActiveDownloadTask(id);
  const task = entry?.task;
  if (task && typeof task.pause === 'function') {
    task.pause();
    return true;
  }
  return false;
}

export function resumeActiveDownloadTask(id) {
  const entry = getActiveDownloadTask(id);
  const task = entry?.task;
  if (task && typeof task.resume === 'function') {
    task.resume();
    return true;
  }
  return false;
}
