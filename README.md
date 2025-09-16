# flutter-rapidsnark-robottest

## Run
### Rapidsnark only:
```bash
./gradlew :app:connectedAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.example.flutter_rapidsnark_example.AppRobotTest#importAndRun_Rapidsnark
```
### Gnark only: 
```bash
./gradlew :app:connectedAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.example.flutter_rapidsnark_example.AppRobotTest#importAndRun_Gnark
```
### IMP1 only:
```bash
./gradlew :app:connectedAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.example.flutter_rapidsnark_example.AppRobotTest#importAndRun_Imp1
```
### All tests in turn:
```bash
./gradlew :app:connectedAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.example.flutter_rapidsnark_example.AppRobotTest#importAndRunAll_fast
```

