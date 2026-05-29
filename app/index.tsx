import { useState, useEffect, useCallback } from 'react';
import {
  View,
  Text,
  StyleSheet,
  FlatList,
  TouchableOpacity,
  Alert,
} from 'react-native';
import { Link, useRouter, useFocusEffect } from 'expo-router';
import * as MediaLibrary from 'expo-media-library';
import { Ionicons } from '@expo/vector-icons';
import { getHistory, deleteRecord, PlaybackRecord } from '../utils/storage';

interface VideoItem {
  id: string;
  uri: string;
  title: string;
  duration: number;
}

export default function HomeScreen() {
  const [activeTab, setActiveTab] = useState<'local' | 'history'>('local');
  const [videos, setVideos] = useState<VideoItem[]>([]);
  const [history, setHistory] = useState<PlaybackRecord[]>([]);
  const [hasPermission, setHasPermission] = useState(false);
  const router = useRouter();

  useEffect(() => {
    (async () => {
      const { status } = await MediaLibrary.requestPermissionsAsync();
      setHasPermission(status === 'granted');
      if (status === 'granted') loadVideos();
    })();
  }, []);

  useFocusEffect(
    useCallback(() => {
      loadHistory();
    }, [])
  );

  const loadVideos = async () => {
    try {
      const media = await MediaLibrary.getAssetsAsync({
        mediaType: 'video' as any,
        first: 100,
        sortBy: 'creationTime' as any,
      });
      setVideos(media.assets.map(asset => ({
        id: asset.id,
        uri: asset.uri,
        title: asset.filename,
        duration: asset.duration,
      })));
    } catch (error) {
      console.error('加载视频失败:', error);
    }
  };

  const loadHistory = async () => {
    setHistory(await getHistory());
  };

  const handleVideoPress = (uri: string, title: string) => {
    router.push({ pathname: '/player', params: { uri, title } });
  };

  const handleDeleteHistory = (uri: string) => {
    Alert.alert('确认删除', '确定要从历史记录中删除吗？', [
      { text: '取消', style: 'cancel' },
      {
        text: '删除',
        style: 'destructive',
        onPress: async () => {
          await deleteRecord(uri);
          loadHistory();
        },
      },
    ]);
  };

  const formatDuration = (seconds: number) => {
    const mins = Math.floor(seconds / 60);
    const secs = Math.floor(seconds % 60);
    return `${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}`;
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

  const renderVideoItem = ({ item }: { item: VideoItem }) => (
    <TouchableOpacity style={styles.card} onPress={() => handleVideoPress(item.uri, item.title)}>
      <Ionicons name="videocam" size={40} color="#1E88E5" />
      <View style={styles.cardContent}>
        <Text style={styles.videoTitle} numberOfLines={1}>{item.title}</Text>
        <Text style={styles.videoDuration}>{formatDuration(item.duration)}</Text>
      </View>
      <Ionicons name="play-circle" size={32} color="#1E88E5" />
    </TouchableOpacity>
  );

  const renderHistoryItem = ({ item }: { item: PlaybackRecord }) => {
    const progress = item.duration > 0 ? item.lastPosition / item.duration : 0;
    return (
      <TouchableOpacity style={styles.card} onPress={() => handleVideoPress(item.uri, item.title)}>
        <Ionicons name="videocam" size={40} color="#1E88E5" />
        <View style={styles.cardContent}>
          <Text style={styles.videoTitle} numberOfLines={1}>{item.title}</Text>
          <Text style={styles.videoDuration}>{formatTime(item.lastPosition)} / {formatTime(item.duration)}</Text>
          <View style={styles.progressBar}>
            <View style={[styles.progressFill, { width: `${progress * 100}%` }]} />
          </View>
        </View>
        <TouchableOpacity onPress={() => handleDeleteHistory(item.uri)} style={styles.deleteButton}>
          <Ionicons name="trash-outline" size={24} color="#F44336" />
        </TouchableOpacity>
      </TouchableOpacity>
    );
  };

  if (!hasPermission) {
    return (
      <View style={styles.centerContainer}>
        <Ionicons name="videocam-off" size={64} color="#ccc" />
        <Text style={styles.permissionText}>需要访问存储权限才能查看视频</Text>
        <TouchableOpacity
          style={styles.permissionButton}
          onPress={async () => {
            const { status } = await MediaLibrary.requestPermissionsAsync();
            setHasPermission(status === 'granted');
            if (status === 'granted') loadVideos();
          }}
        >
          <Text style={styles.permissionButtonText}>授权访问</Text>
        </TouchableOpacity>
      </View>
    );
  }

  return (
    <View style={styles.container}>
      <View style={styles.tabBar}>
        <TouchableOpacity
          style={[styles.tab, activeTab === 'local' && styles.activeTab]}
          onPress={() => setActiveTab('local')}
        >
          <Ionicons name="phone-portrait" size={20} color={activeTab === 'local' ? '#1E88E5' : '#666'} />
          <Text style={[styles.tabText, activeTab === 'local' && styles.activeTabText]}>本地视频</Text>
        </TouchableOpacity>
        <TouchableOpacity
          style={[styles.tab, activeTab === 'history' && styles.activeTab]}
          onPress={() => setActiveTab('history')}
        >
          <Ionicons name="time" size={20} color={activeTab === 'history' ? '#1E88E5' : '#666'} />
          <Text style={[styles.tabText, activeTab === 'history' && styles.activeTabText]}>播放历史</Text>
        </TouchableOpacity>
      </View>

      {activeTab === 'local' ? (
        videos.length === 0 ? (
          <View style={styles.centerContainer}>
            <Ionicons name="folder-open" size={64} color="#ccc" />
            <Text style={styles.emptyText}>没有找到视频文件</Text>
          </View>
        ) : (
          <FlatList data={videos} renderItem={renderVideoItem} keyExtractor={item => item.id} contentContainerStyle={styles.list} />
        )
      ) : history.length === 0 ? (
        <View style={styles.centerContainer}>
          <Ionicons name="time" size={64} color="#ccc" />
          <Text style={styles.emptyText}>暂无播放记录</Text>
        </View>
      ) : (
        <FlatList data={history} renderItem={renderHistoryItem} keyExtractor={item => item.uri} contentContainerStyle={styles.list} />
      )}

      <Link href="/settings" asChild>
        <TouchableOpacity style={styles.settingsButton}>
          <Ionicons name="settings" size={28} color="#fff" />
        </TouchableOpacity>
      </Link>
    </View>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: '#f5f5f5' },
  centerContainer: { flex: 1, justifyContent: 'center', alignItems: 'center', padding: 20 },
  tabBar: { flexDirection: 'row', backgroundColor: '#fff', borderBottomWidth: 1, borderBottomColor: '#e0e0e0' },
  tab: { flex: 1, flexDirection: 'row', alignItems: 'center', justifyContent: 'center', paddingVertical: 12, gap: 8 },
  activeTab: { borderBottomWidth: 2, borderBottomColor: '#1E88E5' },
  tabText: { fontSize: 16, color: '#666' },
  activeTabText: { color: '#1E88E5', fontWeight: 'bold' },
  list: { padding: 12 },
  card: { flexDirection: 'row', alignItems: 'center', backgroundColor: '#fff', borderRadius: 12, padding: 12, marginBottom: 8, elevation: 2 },
  cardContent: { flex: 1, marginLeft: 12 },
  videoTitle: { fontSize: 16, fontWeight: '500', color: '#333' },
  videoDuration: { fontSize: 13, color: '#666', marginTop: 4 },
  progressBar: { height: 4, backgroundColor: '#e0e0e0', borderRadius: 2, marginTop: 6 },
  progressFill: { height: '100%', backgroundColor: '#1E88E5', borderRadius: 2 },
  deleteButton: { padding: 8 },
  emptyText: { fontSize: 16, color: '#999', marginTop: 12 },
  permissionText: { fontSize: 16, color: '#666', marginTop: 12, textAlign: 'center' },
  permissionButton: { marginTop: 20, backgroundColor: '#1E88E5', paddingHorizontal: 24, paddingVertical: 12, borderRadius: 8 },
  permissionButtonText: { color: '#fff', fontSize: 16, fontWeight: 'bold' },
  settingsButton: { position: 'absolute', right: 20, bottom: 20, width: 56, height: 56, borderRadius: 28, backgroundColor: '#1E88E5', justifyContent: 'center', alignItems: 'center', elevation: 4 },
});
