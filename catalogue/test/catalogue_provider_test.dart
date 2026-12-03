import 'package:flutter_test/flutter_test.dart';
import 'package:serveeasy_catalogue/bridge/native_bridge.dart';
import 'package:serveeasy_catalogue/data/service_api.dart';
import 'package:serveeasy_catalogue/data/service_model.dart';
import 'package:serveeasy_catalogue/state/catalogue_provider.dart';

class FakeBridge extends NativeBridge {
  int saved = 0;

  @override
  Future<void> serviceSaved() async {
    saved++;
  }
}

void main() {
  test('load fills services and search filters them', () async {
    final provider = CatalogueProvider(MockServiceApi(), FakeBridge());
    await provider.load();
    expect(provider.services.length, 3);

    await provider.search('clean');
    expect(provider.services.length, 1);
    expect(provider.services.first.name, 'Deep Cleaning');
  });

  test('save notifies native side and toggle changes active flag', () async {
    final bridge = FakeBridge();
    final provider = CatalogueProvider(MockServiceApi(), bridge);
    await provider.load();

    const item = ServiceItem(
      id: '',
      name: 'Painting',
      description: 'Wall painting',
      price: 2000,
      active: true,
    );
    final ok = await provider.save(item, isNew: true);
    expect(ok, true);
    expect(bridge.saved, 1);
    expect(provider.services.length, 4);

    final plumbing = provider.services.firstWhere((e) => e.name == 'Plumbing');
    await provider.toggleActive(plumbing);
    final updated = provider.services.firstWhere((e) => e.name == 'Plumbing');
    expect(updated.active, true);
    expect(bridge.saved, 2);
  });
}
