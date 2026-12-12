# PDF2EUICC

An Android app that accepts a PDF shared from Trip.com, extracts LPA activation strings only from Apple or Android eSIM provisioning hyperlinks in the PDF, and offers each result to an installed LPA handler such as EasyEUICC.

## Use

1. Install EasyEUICC and confirm that the phone has a compatible eUICC (built-in or an external supported eUICC).
2. Share the Trip.com eSIM PDF to **PDF2EUICC**, or open PDF2EUICC and select the downloaded PDF.
3. Tap **用 EasyEUICC 打开** beside the matching activation string, then continue in EasyEUICC.

PDF processing is local. The app ignores visible PDF text and QR codes; it reads only URI actions attached to PDF hyperlinks and accepts Apple/Android eSIM provisioning URLs with an exact `carddata=LPA:1$...` value. The app does not upload or persist the PDF or extracted activation information. An activation string is sensitive; only share it with an eSIM manager you trust.

## Build

Open this directory in Android Studio with Android SDK Platform 35 and JDK 17 installed, or build with the wrapper:

```sh
./gradlew :app:assembleDebug
```

To publish an APK, run the **Build and publish APK** workflow from the Actions tab and provide a `vMAJOR.MINOR.PATCH` tag. The workflow runs unit tests and attaches a debug-signed APK to a GitHub Release; a stable production signing key has not been configured.

## Important limitation

This app only passes the LPA activation string to an installed handler. It does not bypass Android's eSIM hardware requirement: a phone without a compatible eUICC cannot install an eSIM merely by opening the link. EasyEUICC also needs a supported eUICC and any required device/system support.
