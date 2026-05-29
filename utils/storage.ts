import AsyncStorage from '@react-native-async-storage/async-storage';

export interface PlaybackRecord {
  uri: string;
  title: string;
  lastPosition: number;
  duration: number;
  lastPlayedTime: number;
}

export interface AppSettings {
  longPressSpeed: number;
  defaultSpeed: number;
}

const HISTORY_KEY = 'playback_history';
const SETTINGS_KEY = 'app_settings';
const MAX_HISTORY = 20;

export async function getHistory(): Promise<PlaybackRecord[]> {
  try {
    const data = await AsyncStorage.getItem(HISTORY_KEY);
    return data ? JSON.parse(data) : [];
  } catch {
    return [];
  }
}

export async function getRecord(uri: string): Promise<PlaybackRecord | null> {
  try {
    const history = await getHistory();
    return history.find(item => item.uri === uri) || null;
  } catch {
    return null;
  }
}

export async function saveRecord(record: PlaybackRecord): Promise<void> {
  try {
    let history = await getHistory();
    history = history.filter(item => item.uri !== record.uri);
    history.unshift(record);
    if (history.length > MAX_HISTORY) {
      history = history.slice(0, MAX_HISTORY);
    }
    await AsyncStorage.setItem(HISTORY_KEY, JSON.stringify(history));
  } catch (error) {
    console.error('保存播放记录失败:', error);
  }
}

export async function deleteRecord(uri: string): Promise<void> {
  try {
    let history = await getHistory();
    history = history.filter(item => item.uri !== uri);
    await AsyncStorage.setItem(HISTORY_KEY, JSON.stringify(history));
  } catch (error) {
    console.error('删除播放记录失败:', error);
  }
}

export async function clearHistory(): Promise<void> {
  try {
    await AsyncStorage.removeItem(HISTORY_KEY);
  } catch (error) {
    console.error('清除历史记录失败:', error);
  }
}

export async function getSettings(): Promise<AppSettings> {
  try {
    const data = await AsyncStorage.getItem(SETTINGS_KEY);
    return data ? JSON.parse(data) : { longPressSpeed: 2.0, defaultSpeed: 1.0 };
  } catch {
    return { longPressSpeed: 2.0, defaultSpeed: 1.0 };
  }
}

export async function saveSettings(settings: AppSettings): Promise<void> {
  try {
    await AsyncStorage.setItem(SETTINGS_KEY, JSON.stringify(settings));
  } catch (error) {
    console.error('保存设置失败:', error);
  }
}
