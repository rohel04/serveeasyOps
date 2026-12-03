import 'package:flutter/foundation.dart';

import '../bridge/native_bridge.dart';
import '../data/service_api.dart';
import '../data/service_model.dart';

class CatalogueProvider extends ChangeNotifier {
  final ServiceApi api;
  final NativeBridge bridge;

  CatalogueProvider(this.api, this.bridge);

  List<ServiceItem> services = [];
  bool loading = false;
  String? error;
  String query = '';

  Future<void> load() async {
    loading = true;
    error = null;
    notifyListeners();
    try {
      services = await api.list(query);
    } catch (e) {
      error = 'Could not load services';
    }
    loading = false;
    notifyListeners();
  }

  Future<void> search(String value) async {
    query = value;
    await load();
  }

  Future<void> _notifyNative() async {
    try {
      await bridge.serviceSaved();
    } catch (e) {
      debugPrint('serviceSaved notify failed: $e');
    }
  }

  Future<bool> save(ServiceItem item, {required bool isNew}) async {
    try {
      if (isNew) {
        await api.create(item);
      } else {
        await api.update(item);
      }
    } catch (e) {
      debugPrint('save failed: $e');
      return false;
    }
    await _notifyNative();
    await load();
    return true;
  }

  Future<void> toggleActive(ServiceItem item) async {
    try {
      await api.setActive(item.id, !item.active);
    } catch (e) {
      debugPrint('toggle failed: $e');
      return;
    }
    await _notifyNative();
    await load();
  }
}
