import 'package:flutter/material.dart';
import 'ui/theme.dart';
import 'ui/screens/home_screen.dart';

void main() {
  WidgetsFlutterBinding.ensureInitialized();
  runApp(const DaniVpnApp());
}

class DaniVpnApp extends StatelessWidget {
  const DaniVpnApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'DaniVpn',
      debugShowCheckedModeBanner: false,
      theme: DaniVpnTheme.darkTheme,
      home: const HomeScreen(),
    );
  }
}
