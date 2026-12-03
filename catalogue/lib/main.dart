import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import 'bridge/native_bridge.dart';
import 'data/service_api.dart';
import 'screens/service_list_screen.dart';
import 'state/catalogue_provider.dart';

void main() => runApp(const CatalogueApp());

class CatalogueApp extends StatefulWidget {
  const CatalogueApp({super.key});

  @override
  State<CatalogueApp> createState() => _CatalogueAppState();
}

class _CatalogueAppState extends State<CatalogueApp> {
  final _bridge = NativeBridge();
  late final Future<ServiceApi> _api = _createApi();

  Future<ServiceApi> _createApi() async {
    String baseUrl;
    try {
      baseUrl = await _bridge.getBaseUrl();
    } catch (_) {
      return MockServiceApi();
    }
    if (baseUrl.isEmpty || baseUrl.contains('mock')) return MockServiceApi();
    return HttpServiceApi(_bridge, baseUrl);
  }

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'Service catalogue',
      theme: ThemeData(colorSchemeSeed: Colors.indigo, useMaterial3: true),
      darkTheme: ThemeData(
        colorSchemeSeed: Colors.indigo,
        brightness: Brightness.dark,
        useMaterial3: true,
      ),
      home: FutureBuilder<ServiceApi>(
        future: _api,
        builder: (context, snapshot) {
          final api = snapshot.data;
          if (api == null) {
            return const Scaffold(
              body: Center(child: CircularProgressIndicator()),
            );
          }
          return ChangeNotifierProvider(
            create: (_) => CatalogueProvider(api, _bridge),
            child: ServiceListScreen(bridge: _bridge),
          );
        },
      ),
    );
  }
}
