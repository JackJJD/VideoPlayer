import { useState, useEffect } from 'react';
import {
  View,
  Text,
  StyleSheet,
  TouchableOpacity,
  Alert,
  Linking,
} from 'react-native';
import { useLocalSearchParams, useRouter } from 'expo-router';
import { Ionicons } from '@expo/vector-icons';
import { saveRecord, getRecord } from '../utils/storage';

export default function PlayerScreen() {
  const { uri, title } = useLocalSearchParams<{ uri: string; title: string }>();
  const router = useRouter();
  const [lastPosition, setLastPosition] = useState(0);

  useEffect(() => {
    restorePosition();
  }, []);

  const restorePosition = async () => {
    if (uri) {
      const record = await getRecord(uri);
      if (record) setLastPosition(record.lastPosition);
    }
  };

  const openVideo = async () => {
    if (uri) {
      try {
        const supported = await Linking.canOpenURL(uri);
        if (supported) {
          await Linking.openURL(uri);
        } else {
          Alert.alert('错误', '无法打开此视频文件');
        }
      } catch (error) {
        Alert.alert('错误', '打开视频失败');
      }
    }
  };

  const handleSaveRecord = async () => {
    if (uri) {
      await saveRecord({
        uri,
        title: title || '未知视频',
        lastPosition: 0,
        duration: 0,
        lastPlayedTime: Date.now(),
      });
      Alert.alert('提示', '已保存到播放历史');
    }
  };

  const formatTime = (ms: number) => {
    const totalSeconds = Math.floor(ms / 1000);
    const hours = Math.floor(totalSeconds / 3600);
    const minutes = Math.floor((totalSeconds % 3600) / 60);
    const seconds = totalSeconds % 60;
    if (hours > 0) {
      return `${hours}:${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}`;
    }
    return `${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}`;
  };

  return (
    <View style={styles.container}>
      <View style={styles.topBar}>
        <TouchableOpacity onPress={() => router.back()} style={styles.backButton}>
          <Ionicons name="arrow-back" size={28} color="#fff" />
        </TouchableOpacity>
        <Text style={styles.title} numberOfLines={1}>{title || '播放视频'}</Text>
        <View style={{ width: 40 }} />
      </View>

      <View style={styles.content}>
        <Ionicons name="videocam" size={100} color="#1E88E5" />
        <Text style={styles.videoTitle}>{title || '视频文件'}</Text>
        {lastPosition > 0 && (
          <Text style={styles.positionText}>上次播放到: {formatTime(lastPosition)}</Text>
        )}
        <TouchableOpacity style={styles.playButton} onPress={openVideo}>
          <Ionicons name="play" size={40} color="#fff" />
          <Text style={styles.playButtonText}>使用系统播放器打开</Text>
        </TouchableOpacity>
        <TouchableOpacity style={styles.saveButton} onPress={handleSaveRecord}>
          <Ionicons name="bookmark" size={24} color="#1E88E5" />
          <Text style={styles.saveButtonText}>保存到播放历史</Text>
        </TouchableOpacity>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: '#000' },
  topBar: { flexDirection: 'row', alignItems: 'center', paddingTop: 50, paddingHorizontal: 16, paddingBottom: 10, backgroundColor: 'rgba(0, 0, 0, 0.8)' },
  backButton: { padding: 8 },
  title: { flex: 1, color: '#fff', fontSize: 18, fontWeight: 'bold', textAlign: 'center', marginHorizontal: 16 },
  content: { flex: 1, justifyContent: 'center', alignItems: 'center', padding: 20 },
  videoTitle: { color: '#fff', fontSize: 20, fontWeight: 'bold', marginTop: 20, textAlign: 'center' },
  positionText: { color: '#1E88E5', fontSize: 16, marginTop: 10 },
  playButton: { flexDirection: 'row', alignItems: 'center', backgroundColor: '#1E88E5', paddingHorizontal: 30, paddingVertical: 15, borderRadius: 30, marginTop: 30, gap: 10 },
  playButtonText: { color: '#fff', fontSize: 18, fontWeight: 'bold' },
  saveButton: { flexDirection: 'row', alignItems: 'center', marginTop: 20, gap: 8 },
  saveButtonText: { color: '#1E88E5', fontSize: 16 },
});
