import { Stack } from 'expo-router';
import { StatusBar } from 'expo-status-bar';

export default function RootLayout() {
  return (
    <>
      <StatusBar style="light" />
      <Stack
        screenOptions={{
          headerStyle: {
            backgroundColor: '#1E88E5',
          },
          headerTintColor: '#fff',
          headerTitleStyle: {
            fontWeight: 'bold',
          },
        }}
      >
        <Stack.Screen name="index" options={{ title: '视频播放器' }} />
        <Stack.Screen name="player" options={{ title: '播放视频', headerShown: false }} />
        <Stack.Screen name="settings" options={{ title: '设置' }} />
      </Stack>
    </>
  );
}
