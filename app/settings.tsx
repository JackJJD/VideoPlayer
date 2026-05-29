import { useState, useEffect } from 'react';
import {
  View,
  Text,
  StyleSheet,
  TouchableOpacity,
  Alert,
} from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { getSettings, saveSettings, clearHistory } from '../utils/storage';

const SPEED_OPTIONS = [1.5, 2.0, 2.5, 3.0, 4.0];
const DEFAULT_SPEED_OPTIONS = [0.5, 0.75, 1.0, 1.25, 1.5, 2.0];

export default function SettingsScreen() {
  const [longPressSpeed, setLongPressSpeed] = useState(2.0);
  const [defaultSpeed, setDefaultSpeed] = useState(1.0);

  useEffect(() => {
    loadSettings();
  }, []);

  const loadSettings = async () => {
    const settings = await getSettings();
    setLongPressSpeed(settings.longPressSpeed);
    setDefaultSpeed(settings.defaultSpeed);
  };

  const handleLongPressSpeedChange = async (speed: number) => {
    setLongPressSpeed(speed);
    await saveSettings({ longPressSpeed: speed, defaultSpeed });
  };

  const handleDefaultSpeedChange = async (speed: number) => {
    setDefaultSpeed(speed);
    await saveSettings({ longPressSpeed, defaultSpeed: speed });
  };

  const handleClearHistory = () => {
    Alert.alert('确认清除', '确定要清除所有播放历史吗？', [
      { text: '取消', style: 'cancel' },
      {
        text: '清除',
        style: 'destructive',
        onPress: async () => {
          await clearHistory();
          Alert.alert('提示', '播放历史已清除');
        },
      },
    ]);
  };

  return (
    <View style={styles.container}>
      <Text style={styles.sectionTitle}>播放设置</Text>

      <View style={styles.card}>
        <Text style={styles.cardTitle}>长按倍速</Text>
        <Text style={styles.cardDescription}>长按屏幕时的播放速度</Text>
        <View style={styles.optionsGrid}>
          {SPEED_OPTIONS.map((speed) => (
            <TouchableOpacity
              key={speed}
              style={[styles.optionButton, longPressSpeed === speed && styles.selectedOption]}
              onPress={() => handleLongPressSpeedChange(speed)}
            >
              <Text style={[styles.optionText, longPressSpeed === speed && styles.selectedOptionText]}>{speed}x</Text>
            </TouchableOpacity>
          ))}
        </View>
      </View>

      <View style={styles.card}>
        <Text style={styles.cardTitle}>默认播放速度</Text>
        <Text style={styles.cardDescription}>视频开始播放时的默认速度</Text>
        <View style={styles.optionsGrid}>
          {DEFAULT_SPEED_OPTIONS.map((speed) => (
            <TouchableOpacity
              key={speed}
              style={[styles.optionButton, defaultSpeed === speed && styles.selectedOption]}
              onPress={() => handleDefaultSpeedChange(speed)}
            >
              <Text style={[styles.optionText, defaultSpeed === speed && styles.selectedOptionText]}>{speed}x</Text>
            </TouchableOpacity>
          ))}
        </View>
      </View>

      <View style={styles.card}>
        <TouchableOpacity style={styles.dangerButton} onPress={handleClearHistory}>
          <Ionicons name="trash" size={20} color="#F44336" />
          <Text style={styles.dangerButtonText}>清除播放历史</Text>
        </TouchableOpacity>
      </View>

      <View style={styles.card}>
        <Text style={styles.cardTitle}>使用说明</Text>
        <View style={styles.helpItem}>
          <Ionicons name="finger-print" size={20} color="#1E88E5" />
          <Text style={styles.helpText}>长按屏幕：临时加速播放</Text>
        </View>
        <View style={styles.helpItem}>
          <Ionicons name="swap-horizontal" size={20} color="#1E88E5" />
          <Text style={styles.helpText}>左右滑动：快进/快退</Text>
        </View>
        <View style={styles.helpItem}>
          <Ionicons name="play-skip-back" size={20} color="#1E88E5" />
          <Text style={styles.helpText}>双击左侧：快退10秒</Text>
        </View>
        <View style={styles.helpItem}>
          <Ionicons name="play-skip-forward" size={20} color="#1E88E5" />
          <Text style={styles.helpText}>双击右侧：快进10秒</Text>
        </View>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: '#f5f5f5', padding: 16 },
  sectionTitle: { fontSize: 22, fontWeight: 'bold', color: '#1E88E5', marginBottom: 16 },
  card: { backgroundColor: '#fff', borderRadius: 12, padding: 16, marginBottom: 12, elevation: 2 },
  cardTitle: { fontSize: 18, fontWeight: 'bold', color: '#333' },
  cardDescription: { fontSize: 13, color: '#666', marginTop: 4, marginBottom: 12 },
  optionsGrid: { flexDirection: 'row', flexWrap: 'wrap', gap: 10 },
  optionButton: { paddingHorizontal: 20, paddingVertical: 10, borderRadius: 20, backgroundColor: '#f0f0f0', borderWidth: 1, borderColor: '#e0e0e0' },
  selectedOption: { backgroundColor: '#1E88E5', borderColor: '#1E88E5' },
  optionText: { fontSize: 15, color: '#333' },
  selectedOptionText: { color: '#fff', fontWeight: 'bold' },
  dangerButton: { flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 8, paddingVertical: 12 },
  dangerButtonText: { color: '#F44336', fontSize: 16, fontWeight: '500' },
  helpItem: { flexDirection: 'row', alignItems: 'center', gap: 12, marginTop: 12 },
  helpText: { fontSize: 14, color: '#666' },
});
